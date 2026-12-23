package org.galaxio.gatling.amqp.client

import io.gatling.core.action.Action
import io.gatling.core.actor.ActorRef
import io.gatling.core.session.Session
import org.galaxio.gatling.amqp.AmqpCheck
import org.galaxio.gatling.amqp.client.AmqpMessageTrackerActor.{MessagePublished, RequestRegistered, RequestUnregistered}

class AmqpMessageTracker(actor: ActorRef[AmqpMessageTrackerActor.AmqpMessage]) {

  /** Announces a request before it is published, so that a reply which comes before [[track]] is kept for it. */
  private[amqp] def register(matchId: String): Unit = actor ! RequestRegistered(matchId)

  /** Takes back [[register]] for a request that could not be published. */
  private[amqp] def unregister(matchId: String): Unit = actor ! RequestUnregistered(matchId)

  def track(
      matchId: String,
      sent: Long,
      replyTimeout: Long,
      checks: List[AmqpCheck],
      session: Session,
      next: Action,
      requestName: String,
      silent: Boolean = false,
      onComplete: Option[() => Unit] = None,
  ): Unit =
    actor ! MessagePublished(
      matchId,
      sent,
      replyTimeout,
      checks,
      session,
      next,
      requestName,
      silent,
      onComplete,
    )
}
