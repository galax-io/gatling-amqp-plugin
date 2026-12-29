package org.galaxio.gatling.amqp

import com.eatthepath.uuid.FastUUID
import com.rabbitmq.client.BuiltinExchangeType
import org.galaxio.gatling.amqp.request.AmqpProtocolMessage

import java.util.UUID
import scala.annotation.nowarn

/** Types stay in this package object to preserve 1.x MiMa binary compatibility (`.../package$Foo`). */
package object protocol {
  @nowarn("cat=lint-package-object-classes")
  sealed trait DeliveryMode {
    val mode: Int
  }

  @nowarn("cat=lint-package-object-classes")
  final case class Persistent(mode: Int = 2)    extends DeliveryMode
  @nowarn("cat=lint-package-object-classes")
  final case class NonPersistent(mode: Int = 1) extends DeliveryMode

  @nowarn("cat=lint-package-object-classes")
  trait AmqpMessageMatcher {
    def prepareRequest(msg: AmqpProtocolMessage): AmqpProtocolMessage = msg
    def requestMatchId(msg: AmqpProtocolMessage): String
    def responseMatchId(msg: AmqpProtocolMessage): String
  }

  object MessageIdMessageMatcher extends AmqpMessageMatcher {
    override def requestMatchId(msg: AmqpProtocolMessage): String  = msg.messageId
    override def responseMatchId(msg: AmqpProtocolMessage): String = msg.messageId
  }

  object CorrelationIdMessageMatcher extends AmqpMessageMatcher {
    override def prepareRequest(msg: AmqpProtocolMessage): AmqpProtocolMessage =
      msg.correlationId(FastUUID.toString(UUID.randomUUID))
    override def requestMatchId(msg: AmqpProtocolMessage): String              = msg.correlationId
    override def responseMatchId(msg: AmqpProtocolMessage): String             = msg.correlationId
  }

  @nowarn("cat=lint-package-object-classes")
  case class AmqpProtocolMessageMatcher(extractId: AmqpProtocolMessage => String) extends AmqpMessageMatcher {
    override def requestMatchId(msg: AmqpProtocolMessage): String  = extractId(msg)
    override def responseMatchId(msg: AmqpProtocolMessage): String = extractId(msg)
  }

  @deprecated("The connection factory builder is replaced in 2.0; it will be removed there.", since = "1.5.0")
  case object RabbitMQConnectionFactoryBuilderBase {
    def host(host: String): RabbitMQConnectionFactoryBuilder = RabbitMQConnectionFactoryBuilder(host = Some(host))

    /** Builder with default connection factory settings
      */
    def default: RabbitMQConnectionFactoryBuilder = RabbitMQConnectionFactoryBuilder()
  }

  @nowarn("cat=lint-package-object-classes")
  sealed trait AmqpChannelInitAction

  @nowarn("cat=lint-package-object-classes")
  final case class QueueDeclare(q: AmqpQueue)       extends AmqpChannelInitAction
  @nowarn("cat=lint-package-object-classes")
  final case class ExchangeDeclare(e: AmqpExchange) extends AmqpChannelInitAction
  @nowarn("cat=lint-package-object-classes")
  final case class BindQueue(queueName: String, exchangeName: String, routingKey: String, args: Map[String, Any])
      extends AmqpChannelInitAction

  type AmqpChannelInitActions = List[AmqpChannelInitAction]

  @nowarn("cat=lint-package-object-classes")
  final case class AmqpExchange(
      name: String,
      exchangeType: BuiltinExchangeType,
      durable: Boolean,
      autoDelete: Boolean,
      arguments: Map[String, Any],
  )

  @nowarn("cat=lint-package-object-classes")
  final case class AmqpQueue(
      name: String,
      durable: Boolean,
      exclusive: Boolean,
      autoDelete: Boolean,
      arguments: Map[String, Any],
  )
}
