package org.galaxio.gatling.amqp

import com.typesafe.scalalogging.StrictLogging
import org.galaxio.gatling.amqp.request.AmqpProtocolMessage

package object action {

  trait AmqpLogging extends StrictLogging {
    def logMessage(text: => String, msg: AmqpProtocolMessage): Unit = {
      logger.debug(text)
      logger.trace(msg.toString)
    }
  }

  /** The first message along the cause chain. The RabbitMQ client wraps the broker's answer in an `IOException` without a
    * message of its own, and Gatling's log writer cannot take a null one.
    */
  private[action] def failureReason(e: Throwable): String =
    Iterator
      .iterate(Option(e))(_.flatMap(cause => Option(cause.getCause)))
      .takeWhile(_.isDefined)
      .flatten
      .flatMap(cause => Option(cause.getMessage))
      .find(_.nonEmpty)
      .getOrElse(e.getClass.getName)

}
