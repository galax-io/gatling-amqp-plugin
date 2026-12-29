package org.galaxio.gatling.amqp

import com.rabbitmq.client.MessageProperties
import io.gatling.commons.validation.Validation
import io.gatling.core.session.{Expression, Session}

import java.nio.charset.Charset
import scala.annotation.nowarn

/** Types stay in this package object to preserve 1.x MiMa binary compatibility (`.../package$Foo`). */
package object request {

  @nowarn("cat=lint-package-object-classes")
  sealed trait AmqpExchange

  @nowarn("cat=lint-package-object-classes")
  case class AmqpTopicExchange(name: Expression[String], routingKey: Expression[String], durable: Boolean = false)
      extends AmqpExchange

  @nowarn("cat=lint-package-object-classes")
  case class AmqpDirectExchange(name: Expression[String], routingKey: Expression[String], durable: Boolean = false)
      extends AmqpExchange

  @nowarn("cat=lint-package-object-classes")
  case class AmqpQueueExchange(name: Expression[String], durable: Boolean = false) extends AmqpExchange

  @nowarn("cat=lint-package-object-classes")
  sealed trait AmqpMessage {
    private[amqp] def amqpProtocolMessage(session: Session): Validation[AmqpProtocolMessage]
  }

  @nowarn("cat=lint-package-object-classes")
  case class TextAmqpMessage(text: Expression[String], charset: Charset) extends AmqpMessage {
    override private[amqp] def amqpProtocolMessage(session: Session) =
      text(session).map(str => AmqpProtocolMessage(MessageProperties.MINIMAL_BASIC, str.getBytes(charset)))
  }
  @nowarn("cat=lint-package-object-classes")
  case class BytesAmqpMessage(bytes: Expression[Array[Byte]])            extends AmqpMessage {
    override private[amqp] def amqpProtocolMessage(session: Session) =
      bytes(session).map(AmqpProtocolMessage(MessageProperties.MINIMAL_BASIC, _))
  }

}
