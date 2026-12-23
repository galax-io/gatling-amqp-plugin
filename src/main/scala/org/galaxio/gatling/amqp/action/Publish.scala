package org.galaxio.gatling.amqp.action

import io.gatling.commons.stats.{KO, OK}
import io.gatling.commons.util.Clock
import io.gatling.core.action.Action
import io.gatling.core.actor.ActorRef
import io.gatling.core.controller.throttle.Throttler
import io.gatling.core.session.{Expression, Session}
import io.gatling.core.stats.StatsEngine
import org.galaxio.gatling.amqp.client.AmqpPublisher
import org.galaxio.gatling.amqp.protocol.AmqpComponents
import org.galaxio.gatling.amqp.request.{AmqpAttributes, AmqpProtocolMessage}

class Publish(
    attributes: AmqpAttributes,
    components: AmqpComponents,
    val statsEngine: StatsEngine,
    val clock: Clock,
    val next: Action,
    throttler: Option[ActorRef[Throttler.Command]],
) extends AmqpAction(attributes, components, throttler) {
  override val name: String = genName("amqpPublish")

  override val requestName: Expression[String] = attributes.requestName

  override protected def publishAndLogMessage(
      requestNameString: String,
      msg: AmqpProtocolMessage,
      session: Session,
      publisher: AmqpPublisher,
  ): Unit = {
    val now = clock.nowMillis
    try {
      publisher.publish(msg, session)
      if (logger.underlying.isDebugEnabled) {
        logMessage(s"Message sent user=${session.userId} AMQPMessageID=${msg.messageId}", msg)
      }
      if (!attributes.silent)
        statsEngine.logResponse(session.scenario, session.groups, requestNameString, now, clock.nowMillis, OK, None, None)
      next ! session
    } catch {
      case e: Throwable =>
        val reason = failureReason(e)
        logger.error(s"Failed to publish message for request '$requestNameString': $reason", e)
        if (!attributes.silent)
          statsEngine.logResponse(
            session.scenario,
            session.groups,
            requestNameString,
            now,
            clock.nowMillis,
            KO,
            Some("500"),
            Some(reason),
          )
        next ! session.markAsFailed
    }
  }
}
