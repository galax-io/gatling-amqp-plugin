package org.galaxio.gatling.amqp.client

import com.typesafe.scalalogging.StrictLogging
import io.gatling.commons.stats.{KO, OK, Status}
import io.gatling.commons.util.Clock
import io.gatling.commons.validation.Failure
import io.gatling.core.action.Action
import io.gatling.core.actor.{Actor, Behavior}
import io.gatling.core.check.Check
import io.gatling.core.session.Session
import io.gatling.core.stats.StatsEngine
import org.galaxio.gatling.amqp.AmqpCheck
import org.galaxio.gatling.amqp.client.AmqpMessageTrackerActor._
import org.galaxio.gatling.amqp.request.AmqpProtocolMessage

import scala.collection.mutable // scalafix:ok DisableSyntax.mutableCollection
import scala.concurrent.duration._

object AmqpMessageTrackerActor {

  sealed trait AmqpMessage

  final case class MessagePublished(
      matchId: String,
      sent: Long,
      replyTimeout: Long,
      checks: List[AmqpCheck],
      session: Session,
      next: Action,
      requestName: String,
      silent: Boolean = false,
      onComplete: Option[() => Unit] = None,
  ) extends AmqpMessage

  final case class MessageConsumed(
      matchId: String,
      received: Long,
      message: AmqpProtocolMessage,
  ) extends AmqpMessage

  private[client] final case class RequestRegistered(matchId: String) extends AmqpMessage

  private[client] final case class RequestUnregistered(matchId: String) extends AmqpMessage

  case object TimeoutScan extends AmqpMessage
}

/** Single-threaded actor holding correlation maps and a reusable timeout buffer confined to the actor mailbox. */
class AmqpMessageTrackerActor(name: String, statsEngine: StatsEngine, clock: Clock)
    extends Actor[AmqpMessageTrackerActor.AmqpMessage](name) with StrictLogging {

  private val sentMessages       = mutable.HashMap.empty[String, MessagePublished]
  // Requests being published, each with its reply if that has already come.
  private val registeredRequests = mutable.HashMap.empty[String, Option[MessageConsumed]]
  private val timedOutMessages   = mutable.ArrayBuffer.empty[MessagePublished]

  private var periodicTimeoutScanTriggered = false // scalafix:ok DisableSyntax.var

  private def triggerPeriodicTimeoutScan(): Unit =
    if (!periodicTimeoutScanTriggered) {
      periodicTimeoutScanTriggered = true
      scheduler.scheduleAtFixedRate(1000.millis) {
        self ! TimeoutScan
      }
    }

  override def init(): Behavior[AmqpMessageTrackerActor.AmqpMessage] = {
    case RequestRegistered(matchId) =>
      registeredRequests += matchId -> None
      stay

    case RequestUnregistered(matchId) =>
      registeredRequests -= matchId
      stay

    // message was sent; complete it if its reply has already come, else add the timestamps to the map
    case messageSent: MessagePublished =>
      registeredRequests.remove(messageSent.matchId).flatten match {
        case Some(reply) => complete(messageSent, reply)
        case None        =>
          sentMessages += messageSent.matchId -> messageSent
          if (messageSent.replyTimeout > 0) {
            triggerPeriodicTimeoutScan()
          }
      }
      stay

    // message was received; publish stats and remove from the map
    case reply @ MessageConsumed(matchId, _, _) =>
      // if key is missing, message was already acked and is a dup, or request timeout
      sentMessages.remove(matchId) match {
        case Some(messageSent)                                      => complete(messageSent, reply)
        case None if registeredRequests.get(matchId).contains(None) =>
          registeredRequests += matchId -> Some(reply)
        case None                                                   =>
          logger.debug(s"Received reply for unknown or already-handled matchId: $matchId")
      }
      stay

    case TimeoutScan =>
      val now = clock.nowMillis
      sentMessages.valuesIterator.foreach { messagePublished =>
        val replyTimeout = messagePublished.replyTimeout
        if (replyTimeout > 0 && (now - messagePublished.sent) > replyTimeout) {
          timedOutMessages += messagePublished
        }
      }

      for (
        MessagePublished(matchId, sent, replyTimeout, _, session, next, requestName, silent, onComplete) <- timedOutMessages
      ) {
        val elapsed = now - sent
        sentMessages.remove(matchId)
        logger.debug(s"Reply timeout for matchId=$matchId after ${elapsed}ms (request: $requestName)")
        executeNext(
          session.markAsFailed,
          sent,
          now,
          KO,
          next,
          requestName,
          None,
          Some(s"Reply timeout after ${elapsed}ms (limit: ${replyTimeout}ms)"),
          silent,
        )
        onComplete.foreach(_())
      }
      timedOutMessages.clear()
      stay
  }

  /** The response time is counted from the end of publishing. A reply that came before it took no time after it. */
  private def complete(request: MessagePublished, reply: MessageConsumed): Unit = {
    import request._
    processMessage(session, math.min(sent, reply.received), reply.received, checks, reply.message, next, requestName, silent)
    onComplete.foreach(_())
  }

  private def executeNext(
      session: Session,
      sent: Long,
      received: Long,
      status: Status,
      next: Action,
      requestName: String,
      responseCode: Option[String],
      message: Option[String],
      silent: Boolean,
  ): Unit = {
    if (!silent)
      statsEngine.logResponse(
        session.scenario,
        session.groups,
        requestName,
        sent,
        received,
        status,
        responseCode,
        message,
      )
    next ! session.logGroupRequestTimings(sent, received)
  }

  private def processMessage(
      session: Session,
      sent: Long,
      received: Long,
      checks: List[AmqpCheck],
      message: AmqpProtocolMessage,
      next: Action,
      requestName: String,
      silent: Boolean,
  ): Unit = {
    val (newSession, error) = Check.check(message, session, checks)
    error match {
      case Some(Failure(errorMessage)) =>
        executeNext(
          newSession.markAsFailed,
          sent,
          received,
          KO,
          next,
          requestName,
          message.responseCode,
          Some(errorMessage),
          silent,
        )
      case _                           =>
        executeNext(newSession, sent, received, OK, next, requestName, message.responseCode, message.responseCode, silent)
    }
  }
}
