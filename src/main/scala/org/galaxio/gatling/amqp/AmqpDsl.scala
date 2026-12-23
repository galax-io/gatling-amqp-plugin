package org.galaxio.gatling.amqp

import com.rabbitmq.client.{BuiltinExchangeType, ConnectionFactory}
import org.galaxio.gatling.amqp.protocol._
import io.gatling.core.action.builder.ActionBuilder
import io.gatling.core.config.GatlingConfiguration
import io.gatling.core.session.Expression
import org.galaxio.gatling.amqp.checks.AmqpCheckSupport
import org.galaxio.gatling.amqp.request.{AmqpDslBuilderBase, ConsumeDslBuilder, PublishDslBuilder, RequestReplyDslBuilder}

trait AmqpDsl extends AmqpCheckSupport {
  def amqp(implicit configuration: GatlingConfiguration): AmqpProtocolBuilderBase.type = AmqpProtocolBuilderBase

  def amqp(requestName: Expression[String]): AmqpDslBuilderBase = AmqpDslBuilderBase(requestName)

  @deprecated(
    "rabbitmq is replaced in 2.0 by the broker configuration of the protocol; it will be removed there.",
    since = "1.5.0",
  )
  def rabbitmq(implicit configuration: GatlingConfiguration): RabbitMQConnectionFactoryBuilderBase.type =
    RabbitMQConnectionFactoryBuilderBase

  @deprecated(
    "rabbitReceiver is replaced in 2.0 by the broker configuration of the protocol; it will be removed there.",
    since = "1.5.0",
  )
  def rabbitReceiver(implicit configuration: GatlingConfiguration): RabbitMQConnectionFactoryBuilderBase.type =
    RabbitMQConnectionFactoryBuilderBase

  def queue(
      name: String,
      durable: Boolean = true,
      exclusive: Boolean = false,
      autoDelete: Boolean = true,
      arguments: Map[String, Any] = Map.empty,
  ): AmqpQueue =
    AmqpQueue(name, durable, exclusive, autoDelete, arguments)

  def exchange(
      name: String,
      exchangeType: BuiltinExchangeType,
      durable: Boolean = true,
      autoDelete: Boolean = true,
      arguments: Map[String, Any] = Map.empty,
  ): AmqpExchange =
    AmqpExchange(name, exchangeType, durable, autoDelete, arguments)

  implicit def amqpProtocolBuilder2amqpProtocol(builder: AmqpProtocolBuilder): AmqpProtocol = builder.build

  implicit def amqpPublishDslBuilder2ActionBuilder(builder: PublishDslBuilder): ActionBuilder = builder.build()

  implicit def amqpRequestReplyDslBuilder2ActionBuilder(builder: RequestReplyDslBuilder): ActionBuilder =
    builder.build()

  implicit def amqpConsumeDslBuilder2ActionBuilder(builder: ConsumeDslBuilder): ActionBuilder =
    builder.build()

  @deprecated("The connection factory builder is replaced in 2.0; it will be removed there.", since = "1.5.0")
  implicit def rabbitMQ2ConnectionFactory(builder: RabbitMQConnectionFactoryBuilder): ConnectionFactory = builder.build
}
