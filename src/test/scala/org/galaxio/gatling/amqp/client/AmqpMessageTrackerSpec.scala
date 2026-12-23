package org.galaxio.gatling.amqp.client

import com.rabbitmq.client.MessageProperties
import io.gatling.commons.stats.{KO, OK, Status}
import io.gatling.commons.util.DefaultClock
import io.gatling.core.action.Action
import io.gatling.core.actor.ActorSystem
import io.gatling.core.session.Session
import io.gatling.core.stats.NoOpStatsEngine
import org.galaxio.gatling.amqp.client.AmqpMessageTrackerActor.MessageConsumed
import org.galaxio.gatling.amqp.request.AmqpProtocolMessage
import org.scalatest.BeforeAndAfterAll
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec

import java.util.concurrent.{LinkedBlockingQueue, TimeUnit}

class AmqpMessageTrackerSpec extends AnyWordSpec with Matchers with BeforeAndAfterAll {

  private lazy val system     = new ActorSystem
  private lazy val eventLoops = new io.netty.channel.nio.NioEventLoopGroup(1)

  override def afterAll(): Unit = {
    system.close()
    eventLoops.shutdownGracefully()
    super.afterAll()
  }

  private case class Response(start: Long, end: Long, status: Status)

  private class Fixture {
    val responses = new LinkedBlockingQueue[Response]()

    private val stats = new NoOpStatsEngine {
      override def logResponse(
          scenario: String,
          groups: List[String],
          requestName: String,
          start: Long,
          end: Long,
          status: Status,
          responseCode: Option[String],
          message: Option[String],
      ): Unit = responses.add(Response(start, end, status))
    }
    private val actor = system.actorOf(new AmqpMessageTrackerActor("tracker", stats, new DefaultClock))
    private val next  = new Action {
      override def name: String                    = "test-terminal"
      override def execute(session: Session): Unit = ()
    }
    val tracker       = new AmqpMessageTracker(actor)

    def track(id: String, sent: Long, replyTimeout: Long = 0L): Unit =
      tracker.track(id, sent, replyTimeout, Nil, Session("scenario", 0L, eventLoops.next()), next, "rpc")

    def reply(id: String, received: Long): Unit =
      actor ! MessageConsumed(id, received, AmqpProtocolMessage(MessageProperties.MINIMAL_BASIC, Array.emptyByteArray))

    def response(): Option[Response] = Option(responses.poll(500, TimeUnit.MILLISECONDS))
  }

  "AmqpMessageTracker" should {
    "complete a request whose reply came between its registration and the end of its publishing" in new Fixture {
      tracker.register("id")
      reply("id", received = 90L)
      track("id", sent = 100L)

      response() shouldBe Some(Response(90L, 90L, OK)) // never a negative response time
    }

    "measure an ordinary reply from the end of publishing" in new Fixture {
      tracker.register("id")
      track("id", sent = 100L)
      reply("id", received = 130L)

      response() shouldBe Some(Response(100L, 130L, OK))
    }

    "complete a request only once" in new Fixture {
      tracker.register("id")
      reply("id", received = 90L)
      reply("id", received = 95L)
      track("id", sent = 100L)
      reply("id", received = 110L)

      response() shouldBe Some(Response(90L, 90L, OK))
      response() shouldBe None
    }

    "drop the reply of a request that could not be published" in new Fixture {
      tracker.register("id")
      reply("id", received = 90L)
      tracker.unregister("id")
      track("id", sent = System.currentTimeMillis(), replyTimeout = 1L) // the same id again, without a reply of its own

      Option(responses.poll(5, TimeUnit.SECONDS)).map(_.status) shouldBe Some(KO)
    }

    "drop a reply to an unknown request" in new Fixture {
      reply("id", received = 90L)
      track("id", sent = 100L)

      response() shouldBe None
    }
  }
}
