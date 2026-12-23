package org.galaxio.gatling.amqp.integration

import com.dimafeng.testcontainers.{ForAllTestContainer, RabbitMQContainer}
import com.rabbitmq.client.ConnectionFactory
import io.gatling.commons.util.DefaultClock
import io.gatling.core.actor.ActorSystem
import io.gatling.core.stats.NoOpStatsEngine
import org.galaxio.gatling.amqp.client.{AmqpConnectionPool, TrackerPool}
import org.galaxio.gatling.amqp.protocol.MessageIdMessageMatcher
import org.galaxio.gatling.amqp.tags.DockerTest
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec
import org.testcontainers.utility.DockerImageName

import java.util.concurrent.Executors
import scala.concurrent.duration._
import scala.concurrent.{Await, ExecutionContext, Future}

class TrackerPoolIntegrationSpec extends AnyWordSpec with Matchers with ForAllTestContainer {

  override val container: RabbitMQContainer = RabbitMQContainer(
    DockerImageName.parse("rabbitmq:3.13-management-alpine"),
  )

  private def newConnectionFactory: ConnectionFactory = {
    val cf = new ConnectionFactory()
    cf.setHost(container.host)
    cf.setPort(container.amqpPort)
    cf.setUsername(container.adminUsername)
    cf.setPassword(container.adminPassword)
    cf
  }

  "TrackerPool" should {
    "hold exactly one subscription for a request while others complete" taggedAs DockerTest in {
      val queue      = "tracker_shared"
      val users      = 2
      val system     = new ActorSystem
      val pool       = new AmqpConnectionPool(newConnectionFactory, 1, 4)
      val connection = newConnectionFactory.newConnection()
      val executor   = Executors.newFixedThreadPool(users)
      try {
        implicit val ec: ExecutionContext = ExecutionContext.fromExecutor(executor)
        val trackers                      = new TrackerPool(pool, system, new NoOpStatsEngine, new DefaultClock)
        connection.createChannel().queueDeclare(queue, false, false, false, null)

        // Each user takes the subscription, looks at the broker and gives it back: the last one of a moment closes it.
        // No consumer means that no reply comes; a second one, not cancelled yet, takes a part of the replies away.
        val wrong = Future.traverse((1 to users).toList) { _ =>
          Future {
            val channel = connection.createChannel()
            (1 to 200).count { _ =>
              trackers.acquire(queue, 1, MessageIdMessageMatcher, None)
              try channel.consumerCount(queue) != 1L
              finally trackers.decrementPendingAndEvict(queue)
            }
          }
        }

        Await.result(wrong, 60.seconds).sum shouldBe 0
        connection.createChannel().consumerCount(queue) shouldBe 0L // and nothing is left after the last one
      } finally {
        executor.shutdownNow()
        connection.close()
        pool.close()
        system.close()
      }
    }
  }
}
