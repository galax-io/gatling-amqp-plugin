package org.galaxio.gatling.amqp.protocol

import com.rabbitmq.client.ConnectionFactory
import org.galaxio.gatling.amqp.request.AmqpProtocolMessage

case class AmqpProtocolBuilder(
    requestConnectionFactory: ConnectionFactory,
    replyConnectionFactory: ConnectionFactory,
    deliveryMode: DeliveryMode = NonPersistent(),
    messageMatcher: AmqpMessageMatcher = MessageIdMessageMatcher,
    consumerThreadsCount: Int = 1,
    replyTimeout: Option[Long] = None,
    responseTransformer: Option[AmqpProtocolMessage => AmqpProtocolMessage] = None,
    initActions: AmqpChannelInitActions = Nil,
    replyInitActions: AmqpChannelInitActions = Nil,
    channelPoolSize: Int = 16,
    publisherConfirms: Boolean = false,
) {

  def usePersistentDeliveryMode: AmqpProtocolBuilder    = copy(deliveryMode = Persistent())
  def useNonPersistentDeliveryMode: AmqpProtocolBuilder = copy(deliveryMode = NonPersistent())

  def matchByMessageId: AmqpProtocolBuilder =
    messageMatcher(MessageIdMessageMatcher)

  def matchByCorrelationId: AmqpProtocolBuilder =
    messageMatcher(CorrelationIdMessageMatcher)

  def matchByMessage(extractId: AmqpProtocolMessage => String): AmqpProtocolBuilder =
    messageMatcher(AmqpProtocolMessageMatcher(extractId))

  def responseTransform(ext: AmqpProtocolMessage => AmqpProtocolMessage): AmqpProtocolBuilder =
    copy(responseTransformer = Some(ext))

  private def messageMatcher(matcher: AmqpMessageMatcher) =
    copy(messageMatcher = matcher)

  @deprecated("replyTimeout(Long) is replaced by a default reply timeout of the protocol in 2.0.", since = "1.4.0")
  def replyTimeout(timeout: Long): AmqpProtocolBuilder            = copy(replyTimeout = Some(timeout))
  def consumerThreadsCount(threadCount: Int): AmqpProtocolBuilder = copy(consumerThreadsCount = threadCount)
  def channelPoolSize(size: Int): AmqpProtocolBuilder             = copy(channelPoolSize = size)
  @deprecated(
    "usePublisherConfirms is replaced in 2.0, where a publish waits for the broker confirm by default.",
    since = "1.4.0",
  )
  def usePublisherConfirms: AmqpProtocolBuilder                   = copy(publisherConfirms = true)

  def declare(q: AmqpQueue): AmqpProtocolBuilder    = this.copy(initActions = this.initActions :+ QueueDeclare(q))
  def declare(e: AmqpExchange): AmqpProtocolBuilder = this.copy(initActions = this.initActions :+ ExchangeDeclare(e))

  def bindQueue(
      q: AmqpQueue,
      e: AmqpExchange,
      routingKey: String,
      args: Map[String, Any] = Map.empty,
  ): AmqpProtocolBuilder =
    this.copy(initActions = this.initActions :+ BindQueue(q.name, e.name, routingKey, args))

  def replyDeclare(q: AmqpQueue): AmqpProtocolBuilder    = this.copy(replyInitActions = this.replyInitActions :+ QueueDeclare(q))
  def replyDeclare(e: AmqpExchange): AmqpProtocolBuilder =
    this.copy(replyInitActions = this.replyInitActions :+ ExchangeDeclare(e))

  def replyBindQueue(
      q: AmqpQueue,
      e: AmqpExchange,
      routingKey: String,
      args: Map[String, Any] = Map.empty,
  ): AmqpProtocolBuilder =
    this.copy(replyInitActions = this.replyInitActions :+ BindQueue(q.name, e.name, routingKey, args))

  def build: AmqpProtocol =
    AmqpProtocol(
      requestConnectionFactory,
      replyConnectionFactory,
      deliveryMode,
      replyTimeout,
      consumerThreadsCount,
      messageMatcher,
      responseTransformer,
      initActions,
      replyInitActions,
      channelPoolSize,
      publisherConfirms,
    )
}
