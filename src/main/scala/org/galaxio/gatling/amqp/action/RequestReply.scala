package org.galaxio.gatling.amqp.action

import io.gatling.commons.stats.KO
import io.gatling.commons.util.Clock
import io.gatling.commons.validation.{Failure, Success, Validation}
import io.gatling.core.action.Action
import io.gatling.core.actor.ActorRef
import io.gatling.core.controller.throttle.Throttler
import io.gatling.core.session.Session
import io.gatling.core.stats.StatsEngine
import org.galaxio.gatling.amqp.client.{AmqpMessageTracker, AmqpPublisher}
import org.galaxio.gatling.amqp.protocol.AmqpComponents
import org.galaxio.gatling.amqp.request._

class RequestReply(
    attributes: AmqpAttributes,
    replyDestination: AmqpExchange,
    components: AmqpComponents,
    val statsEngine: StatsEngine,
    val clock: Clock,
    val next: Action,
    throttler: Option[ActorRef[Throttler.Command]],
) extends AmqpAction(attributes, components, throttler) {

  private val replyTimeout = components.protocol.replyTimeout.getOrElse(0L)

  override val name: String = genName("amqpRequestReply")

  private def resolveDestination(dest: AmqpExchange, session: Session): Validation[String] =
    dest match {
      case AmqpDirectExchange(name, _, _) => name(session)
      case AmqpQueueExchange(name, _)     => name(session)
      case AmqpTopicExchange(name, _, _)  => name(session)
    }

  override protected def publishAndLogMessage(
      requestNameString: String,
      msg: AmqpProtocolMessage,
      session: Session,
      publisher: AmqpPublisher,
  ): Unit =
    resolveDestination(replyDestination, session) match {
      case Success(qName)        =>
        val start = clock.nowMillis
        try {
          // Subscribes to the reply queue on its first use, so a missing queue fails here.
          val tracker = components.trackerPool.acquire(
            qName,
            components.protocol.consumersThreadCount,
            components.protocol.messageMatcher,
            components.protocol.responseTransformer,
          )
          publishAndTrack(requestNameString, msg, session, publisher, qName, tracker)
        } catch {
          case e: Throwable =>
            val reason = failureReason(e)
            logger.error(s"Failed to send request-reply for '$requestNameString' (reply queue: $qName): $reason", e)
            fail(requestNameString, session, start, reason)
        }
      case Failure(errorMessage) =>
        logger.error(s"Failed to resolve reply destination: $errorMessage")
        fail(requestNameString, session, clock.nowMillis, errorMessage)
    }

  private def publishAndTrack(
      requestNameString: String,
      msg: AmqpProtocolMessage,
      session: Session,
      publisher: AmqpPublisher,
      qName: String,
      tracker: AmqpMessageTracker,
  ): Unit = {
    val trackerPool = components.trackerPool
    try {
      val id = components.protocol.messageMatcher.requestMatchId(msg)
      // Before publishing: the reply can come before `publish` returns, above all when it waits for a confirm.
      tracker.register(id)
      try publisher.publish(msg, session)
      catch {
        case e: Throwable =>
          tracker.unregister(id)
          throw e
      }
      if (logger.underlying.isDebugEnabled) {
        logMessage(s"Message sent user=${session.userId} AMQPMessageID=${msg.messageId}", msg)
      }
      tracker.track(
        id,
        clock.nowMillis,
        replyTimeout,
        attributes.checks,
        session,
        next,
        requestNameString,
        attributes.silent,
        onComplete = Some(() => trackerPool.decrementPendingAndEvict(qName)),
      )
    } catch {
      case e: Throwable =>
        trackerPool.decrementPendingAndEvict(qName)
        throw e
    }
  }

  private def fail(requestNameString: String, session: Session, start: Long, reason: String): Unit = {
    if (!attributes.silent)
      statsEngine.logResponse(
        session.scenario,
        session.groups,
        requestNameString,
        start,
        clock.nowMillis,
        KO,
        Some("500"),
        Some(reason),
      )
    next ! session.markAsFailed
  }
}
