package org.galaxio.gatling.amqp.integration

import com.dimafeng.testcontainers.{ForAllTestContainer, RabbitMQContainer}
import com.rabbitmq.client.{AMQP, Channel, ConnectionFactory}
import io.gatling.amqp.testkit.CapturingStatsEngine
import io.gatling.commons.stats.{KO, OK}
import io.gatling.commons.util.DefaultClock
import io.gatling.commons.validation.Success
import io.gatling.core.action.Action
import io.gatling.core.actor.ActorSystem
import io.gatling.core.session.{Expression, Session}
import org.galaxio.gatling.amqp.action.RequestReply
import org.galaxio.gatling.amqp.client.{AmqpConnectionPool, TrackerPool}
import org.galaxio.gatling.amqp.protocol._
import org.galaxio.gatling.amqp.request._
import org.galaxio.gatling.amqp.tags.DockerTest
import org.scalatest.BeforeAndAfterAll
import org.scalatest.concurrent.Eventually
import org.scalatest.matchers.should.Matchers
import org.scalatest.time.{Millis, Seconds, Span}
import org.scalatest.wordspec.AnyWordSpec
import org.testcontainers.utility.DockerImageName

import java.util.concurrent.{CompletableFuture, Executors, TimeUnit}

class RequestReplyFailureIntegrationSpec
    extends AnyWordSpec with Matchers with Eventually with ForAllTestContainer with BeforeAndAfterAll {

  override val container: RabbitMQContainer = RabbitMQContainer(
    DockerImageName.parse("rabbitmq:3.13-management-alpine"),
  )

  override implicit val patienceConfig: PatienceConfig = PatienceConfig(Span(5, Seconds), Span(100, Millis))

  private val clock           = new DefaultClock
  private lazy val system     = new ActorSystem
  private lazy val eventLoops = new io.netty.channel.nio.NioEventLoopGroup(1)

  override def afterAll(): Unit = {
    system.close()
    eventLoops.shutdownGracefully()
    super.afterAll()
  }

  private def newConnectionFactory: ConnectionFactory = {
    val cf = new ConnectionFactory()
    cf.setHost(container.host)
    cf.setPort(container.amqpPort)
    cf.setUsername(container.adminUsername)
    cf.setPassword(container.adminPassword)
    cf
  }

  private def static(value: String): Expression[String] = _ => Success(value)

  /** The request-reply action on real pools; `stats` holds the last response. One tracker pool serves every request, as in the
    * plugin: it keeps the subscription of a request apart from the one that the previous request closes.
    */
  private class Fixture(
      replyConnectionFactory: ConnectionFactory = newConnectionFactory,
      consumersThreadCount: Int = 1,
      messageMatcher: AmqpMessageMatcher = MessageIdMessageMatcher,
      publisherConfirms: Boolean = false,
  ) {
    private val protocol    = AmqpProtocol(
      connectionFactory = newConnectionFactory,
      replyConnectionFactory = replyConnectionFactory,
      deliveryMode = NonPersistent(),
      replyTimeout = Some(3000L),
      consumersThreadCount = consumersThreadCount,
      messageMatcher = messageMatcher,
      responseTransformer = None,
      initActions = Nil,
      publisherConfirms = publisherConfirms,
    )
    private val requestPool = new AmqpConnectionPool(protocol.connectionFactory, consumersThreadCount, 4, publisherConfirms)
    private val replyPool   = new AmqpConnectionPool(protocol.replyConnectionFactory, consumersThreadCount, 4)
    val stats               = new CapturingStatsEngine
    private val components  =
      AmqpComponents(protocol, requestPool, replyPool, new TrackerPool(replyPool, system, stats, clock))

    /** Sends one request to `queue` and waits for a reply on `replyQueue`; the result is the session passed to `next`. */
    def request(queue: String, replyQueue: String, silent: Boolean = false): Session = {
      val advanced   = new CompletableFuture[Session]()
      val next       = new Action {
        override def name: String                    = "test-terminal"
        override def execute(session: Session): Unit = advanced.complete(session)
      }
      val attributes = AmqpAttributes(
        requestName = static("rpc"),
        destination = AmqpQueueExchange(static(queue)),
        message = TextAmqpMessage(static("ping"), java.nio.charset.StandardCharsets.UTF_8),
        messageProperties = AmqpMessageProperties(messageId = Some(static("id-1"))),
        silent = silent,
      )
      new RequestReply(attributes, AmqpQueueExchange(static(replyQueue)), components, stats, clock, next, None) !
        Session("test-scenario", 0L, eventLoops.next())
      advanced.get(10, TimeUnit.SECONDS)
    }

    def close(): Unit = {
      requestPool.close()
      replyPool.close()
    }
  }

  private def withFixture(fixture: Fixture)(test: Fixture => Any): Unit =
    try test(fixture)
    finally fixture.close()

  private def withChannel[T](f: Channel => T): T = {
    val connection = newConnectionFactory.newConnection()
    try f(connection.createChannel())
    finally connection.close()
  }

  /** Sends the reply again and again while `test` runs: the plugin drops a reply that comes before it has registered the
    * request, so a single one could be lost.
    */
  private def replyingTo(queue: String)(test: => Any): Unit = {
    val replier    = Executors.newSingleThreadScheduledExecutor()
    val connection = newConnectionFactory.newConnection()
    try {
      val channel    = connection.createChannel()
      val properties = new AMQP.BasicProperties.Builder().messageId("id-1").build()
      replier.scheduleAtFixedRate(
        () => channel.basicPublish("", queue, properties, "pong".getBytes),
        0,
        100,
        TimeUnit.MILLISECONDS,
      )
      test
    } finally {
      replier.shutdown()
      replier.awaitTermination(5, TimeUnit.SECONDS)
      connection.close()
    }
  }

  private def declareQueue(name: String): Unit = withChannel(_.queueDeclare(name, false, false, false, null))

  "RequestReply" should {
    "record a KO with the broker's reason when the reply queue does not exist" taggedAs DockerTest in
      withFixture(new Fixture) { fixture =>
        declareQueue("rpc_missing_reply")
        val session = fixture.request("rpc_missing_reply", "no.such.queue")

        session.isFailed shouldBe true
        fixture.stats.status.get() shouldBe KO
        fixture.stats.code.get() shouldBe Some("500")
        fixture.stats.message.get().getOrElse("") should include("NOT_FOUND - no queue 'no.such.queue'")
        withChannel(_.messageCount("rpc_missing_reply")) shouldBe 0L // no request without a way to get its reply
      }

    "advance without logging a response when silent and the reply queue does not exist" taggedAs DockerTest in
      withFixture(new Fixture) { fixture =>
        declareQueue("rpc_silent")
        fixture.request("rpc_silent", "no.such.queue", silent = true).isFailed shouldBe true

        fixture.stats.latch.getCount shouldBe 1L
        fixture.stats.crashes.get() shouldBe 0
      }

    "succeed once the reply queue exists after a failed attempt" taggedAs DockerTest in
      withFixture(new Fixture) { fixture =>
        declareQueue("rpc_late")
        fixture.request("rpc_late", "rpc_late_replies").isFailed shouldBe true
        declareQueue("rpc_late_replies")
        replyingTo("rpc_late_replies") {
          fixture.request("rpc_late", "rpc_late_replies").isFailed shouldBe false
        }

        fixture.stats.status.get() shouldBe OK
      }

    "get a reply that comes before the broker confirms the request" taggedAs DockerTest in
      withFixture(new Fixture(publisherConfirms = true)) { fixture =>
        declareQueue("rpc_echo") // the request is its own reply, so it often overtakes the confirm

        val failed = (1 to 200).find(_ => fixture.request("rpc_echo", "rpc_echo").isFailed)

        failed shouldBe None
      }

    "record a KO when the message matcher throws" taggedAs DockerTest in {
      val matcher = AmqpProtocolMessageMatcher(_ => throw new IllegalArgumentException("no id in the message"))
      withFixture(new Fixture(messageMatcher = matcher)) { fixture =>
        declareQueue("rpc_matcher")
        fixture.request("rpc_matcher", "rpc_matcher").isFailed shouldBe true

        fixture.stats.status.get() shouldBe KO
        fixture.stats.message.get() shouldBe Some("no id in the message")
      }
    }

    "leave no consumer behind when only some of the reply consumers could be opened" taggedAs DockerTest in {
      val oneChannel = newConnectionFactory
      oneChannel.setRequestedChannelMax(1)
      withFixture(new Fixture(replyConnectionFactory = oneChannel, consumersThreadCount = 2)) { fixture =>
        declareQueue("rpc_partial")
        fixture.request("rpc_partial", "rpc_partial").isFailed shouldBe true

        fixture.stats.status.get() shouldBe KO
        eventually(withChannel(_.consumerCount("rpc_partial")) shouldBe 0L)
      }
    }
  }
}
