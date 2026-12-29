package org.galaxio.gatling.amqp.request

import com.rabbitmq.client.{AMQP, ConnectionFactory}
import io.gatling.commons.validation.Validation
import io.gatling.core.session.{Expression, Session}
import org.galaxio.gatling.amqp.jmh.JmhBenchmark
import org.galaxio.gatling.amqp.protocol.RabbitMQConnectionFactoryBuilder
import org.openjdk.jmh.annotations.Benchmark

class AmqpHotPathBenchmark extends JmhBenchmark {

  private val session: Session = Session("amqp-benchmark", 1L, null).setAll(
    "contentType"   -> "application/json",
    "correlationId" -> "corr-42",
    "replyTo"       -> "reply.queue",
    "deliveryMode"  -> 2,
    "appId"         -> "load-gen",
    "tenant"        -> "acme",
    "region"        -> "eu-west-1",
    "traceId"       -> "trace-123",
    "env"           -> "perf",
  )

  private val emptyProps = AmqpMessageProperties()

  private val typicalProps = AmqpMessageProperties(
    contentType = Some((s: Session) => s("contentType").validate[String]),
    correlationId = Some((s: Session) => s("correlationId").validate[String]),
    replyTo = Some((s: Session) => s("replyTo").validate[String]),
    deliveryMode = Some((s: Session) => s("deliveryMode").validate[Int]),
    appId = Some((s: Session) => s("appId").validate[String]),
  )

  private val propsWithHeaders = typicalProps.copy(
    headers = Map[String, Expression[AnyRef]](
      "tenant"  -> ((s: Session) => s("tenant").validate[String]),
      "region"  -> ((s: Session) => s("region").validate[String]),
      "traceId" -> ((s: Session) => s("traceId").validate[String]),
      "env"     -> ((s: Session) => s("env").validate[String]),
    ),
  )

  private val sslDefaultBuilder = RabbitMQConnectionFactoryBuilder(
    host = Some("localhost"),
    port = Some(5671),
    useSsl = true,
    sslProtocol = None,
  )

  private val sslProtocolBuilder = sslDefaultBuilder.copy(sslProtocol = Some("TLSv1.3"))

  @Benchmark
  def toBasicPropertiesEmpty(): Validation[AMQP.BasicProperties] =
    AmqpMessageProperties.toBasicProperties(emptyProps, session)

  @Benchmark
  def toBasicPropertiesTypical(): Validation[AMQP.BasicProperties] =
    AmqpMessageProperties.toBasicProperties(typicalProps, session)

  @Benchmark
  def toBasicPropertiesWithHeaders(): Validation[AMQP.BasicProperties] =
    AmqpMessageProperties.toBasicProperties(propsWithHeaders, session)

  @Benchmark
  def buildConnectionFactoryWithSslDefault(): ConnectionFactory =
    sslDefaultBuilder.build

  @Benchmark
  def buildConnectionFactoryWithSslTls13(): ConnectionFactory =
    sslProtocolBuilder.build
}
