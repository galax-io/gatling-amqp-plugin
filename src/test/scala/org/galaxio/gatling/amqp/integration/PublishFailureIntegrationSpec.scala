package org.galaxio.gatling.amqp.integration

import com.dimafeng.testcontainers.{ForAllTestContainer, RabbitMQContainer}
import com.rabbitmq.client.{Channel, ConnectionFactory}
import io.gatling.amqp.testkit.CapturingStatsEngine
import io.gatling.commons.stats.KO
import io.gatling.commons.util.DefaultClock
import io.gatling.commons.validation.Success
import io.gatling.core.action.Action
import io.gatling.core.actor.ActorSystem
import io.gatling.core.session.{Expression, Session}
import org.galaxio.gatling.amqp.action.{Publish, RequestReply}
import org.galaxio.gatling.amqp.client.{AmqpConnectionPool, TrackerPool}
import org.galaxio.gatling.amqp.protocol._
import org.galaxio.gatling.amqp.request._
import org.galaxio.gatling.amqp.tags.DockerTest
import org.scalatest.BeforeAndAfterAll
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec
import org.testcontainers.utility.DockerImageName

import java.nio.charset.StandardCharsets
import java.util.concurrent.{CompletableFuture, TimeUnit}

/** Publishing to an exchange that does not exist: with publisher confirms the broker's refusal reaches the action. */
class PublishFailureIntegrationSpec extends AnyWordSpec with Matchers with ForAllTestContainer with BeforeAndAfterAll {

  override val container: RabbitMQContainer = RabbitMQContainer(
    DockerImageName.parse("rabbitmq:3.13-management-alpine"),
  )

  private val clock           = new DefaultClock
  private lazy val system     = new ActorSystem
  private lazy val eventLoops = new io.netty.channel.nio.NioEventLoopGroup(1)

  private lazy val connectionFactory = {
    val cf = new ConnectionFactory()
    cf.setHost(container.host)
    cf.setPort(container.amqpPort)
    cf.setUsername(container.adminUsername)
    cf.setPassword(container.adminPassword)
    cf
  }

  override def afterAll(): Unit = {
    system.close()
    eventLoops.shutdownGracefully()
    super.afterAll()
  }

  private def static(value: String): Expression[String] = _ => Success(value)

  private val attributes = AmqpAttributes(
    requestName = static("to-missing-exchange"),
    destination = AmqpDirectExchange(static("no.such.exchange"), static("key")),
    message = TextAmqpMessage(static("ping"), StandardCharsets.UTF_8),
    messageProperties = AmqpMessageProperties(messageId = Some(static("id-1"))),
  )

  private def withChannel[T](f: Channel => T): T = {
    val connection = connectionFactory.newConnection()
    try f(connection.createChannel())
    finally connection.close()
  }

  /** Runs the action once and returns the session it passes to `next`. */
  private def run(stats: CapturingStatsEngine)(action: (AmqpComponents, Action) => Action): Session = {
    val protocol    = AmqpProtocol(
      connectionFactory = connectionFactory,
      replyConnectionFactory = connectionFactory,
      deliveryMode = NonPersistent(),
      replyTimeout = Some(3000L),
      consumersThreadCount = 1,
      messageMatcher = MessageIdMessageMatcher,
      responseTransformer = None,
      initActions = Nil,
      publisherConfirms = true,
    )
    val requestPool = new AmqpConnectionPool(connectionFactory, 1, 4, publisherConfirms = true)
    val replyPool   = new AmqpConnectionPool(connectionFactory, 1, 4)
    try {
      val advanced   = new CompletableFuture[Session]()
      val next       = new Action {
        override def name: String                    = "test-terminal"
        override def execute(session: Session): Unit = advanced.complete(session)
      }
      val components =
        AmqpComponents(protocol, requestPool, replyPool, new TrackerPool(replyPool, system, stats, clock))
      action(components, next) ! Session("test-scenario", 0L, eventLoops.next())
      val session    = advanced.get(10, TimeUnit.SECONDS)
      withChannel(_.consumerCount("replies")) shouldBe 0L // checked before the pools close
      session
    } finally {
      requestPool.close()
      replyPool.close()
    }
  }

  private def shouldBeRefused(session: Session, stats: CapturingStatsEngine): Any = {
    session.isFailed shouldBe true
    stats.status.get() shouldBe KO
    stats.code.get() shouldBe Some("500")
    stats.message.get().getOrElse("") should include("NOT_FOUND - no exchange 'no.such.exchange'")
  }

  "A refused publish" should {
    "be a KO with the broker's reason in Publish" taggedAs DockerTest in {
      withChannel(_.queueDeclare("replies", false, false, false, null))
      val stats = new CapturingStatsEngine

      val session = run(stats)((components, next) => new Publish(attributes, components, stats, clock, next, None))

      shouldBeRefused(session, stats)
    }

    "be a KO with the broker's reason in RequestReply and leave no consumer on the reply queue" taggedAs DockerTest in {
      withChannel(_.queueDeclare("replies", false, false, false, null))
      val stats = new CapturingStatsEngine

      val session = run(stats)((components, next) =>
        new RequestReply(attributes, AmqpQueueExchange(static("replies")), components, stats, clock, next, None),
      )

      shouldBeRefused(session, stats)
    }
  }
}
