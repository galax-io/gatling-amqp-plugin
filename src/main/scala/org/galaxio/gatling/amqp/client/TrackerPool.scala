package org.galaxio.gatling.amqp.client

import com.rabbitmq.client.{Channel, Delivery}
import io.gatling.commons.util.Clock
import io.gatling.core.actor.ActorSystem
import io.gatling.core.stats.StatsEngine
import io.gatling.core.util.NameGen
import org.galaxio.gatling.amqp.action.AmqpLogging
import org.galaxio.gatling.amqp.client.AmqpMessageTrackerActor.MessageConsumed
import org.galaxio.gatling.amqp.protocol.AmqpMessageMatcher
import org.galaxio.gatling.amqp.request.AmqpProtocolMessage

import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import scala.annotation.tailrec
import scala.util.Try

class TrackerPool(
    pool: AmqpConnectionPool,
    system: ActorSystem,
    statsEngine: StatsEngine,
    clock: Clock,
) extends AmqpLogging with NameGen {

  private val trackers        = new ConcurrentHashMap[String, AmqpMessageTracker]
  private val consumerEntries = new ConcurrentHashMap[String, Vector[(Channel, String)]]
  private val pendingCounts   = new ConcurrentHashMap[String, AtomicInteger]

  def tracker(
      sourceQueue: String,
      listenerThreadCount: Int,
      messageMatcher: AmqpMessageMatcher,
      responseTransformer: Option[AmqpProtocolMessage => AmqpProtocolMessage],
  ): AmqpMessageTracker =
    trackers.computeIfAbsent(
      sourceQueue,
      _ => subscribe(sourceQueue, listenerThreadCount, messageMatcher, responseTransformer),
    )

  private def subscribe(
      sourceQueue: String,
      listenerThreadCount: Int,
      messageMatcher: AmqpMessageMatcher,
      responseTransformer: Option[AmqpProtocolMessage => AmqpProtocolMessage],
  ): AmqpMessageTracker = {
    val actor =
      system.actorOf(new AmqpMessageTrackerActor(genName("amqpTrackerActor"), statsEngine, clock))

    @tailrec
    def openConsumers(remaining: Int, acc: List[(Channel, String)]): List[(Channel, String)] =
      if (remaining <= 0) acc
      else {
        val opened =
          try {
            val consumerChannel = pool.createConsumerChannel
            val consumerTag     = consumerChannel.basicConsume(
              sourceQueue,
              true,
              (_: String, message: Delivery) => {
                val receivedTimestamp = clock.nowMillis
                val amqpMessage       = AmqpProtocolMessage(message.getProperties, message.getBody)
                val replyId           = messageMatcher.responseMatchId(amqpMessage)
                logMessage(
                  s"Message received AmqpMessageID=${message.getProperties.getMessageId} matchId=$replyId",
                  amqpMessage,
                )
                actor ! MessageConsumed(
                  replyId,
                  receivedTimestamp,
                  responseTransformer.map(_(amqpMessage)).getOrElse(amqpMessage),
                )
              },
              (_: String) => (),
            )
            (consumerChannel, consumerTag)
          } catch {
            case e: Throwable =>
              closeConsumers(acc)
              throw e
          }
        openConsumers(remaining - 1, opened :: acc)
      }

    val entries = openConsumers(listenerThreadCount, Nil).reverse.toVector
    consumerEntries.put(sourceQueue, entries)
    new AmqpMessageTracker(actor)
  }

  /** Subscribes to the queue if nobody has yet and counts one more pending request, in one step: in two, another request that
    * completes in between is the last one and closes the subscription this one is about to use. Every call is paired with
    * [[decrementPendingAndEvict]].
    */
  private[amqp] def acquire(
      sourceQueue: String,
      listenerThreadCount: Int,
      messageMatcher: AmqpMessageMatcher,
      responseTransformer: Option[AmqpProtocolMessage => AmqpProtocolMessage],
  ): AmqpMessageTracker =
    trackers.compute(
      sourceQueue,
      (_, current) => {
        val tracker =
          Option(current).getOrElse(subscribe(sourceQueue, listenerThreadCount, messageMatcher, responseTransformer))
        incrementPending(sourceQueue)
        tracker
      },
    )

  def incrementPending(sourceQueue: String): Unit =
    pendingCounts.computeIfAbsent(sourceQueue, _ => new AtomicInteger(0)).incrementAndGet()

  def decrementPendingAndEvict(sourceQueue: String): Unit =
    trackers.compute(
      sourceQueue,
      (_, current) => {
        val remaining = Option(pendingCounts.get(sourceQueue)).map(_.decrementAndGet())
        if (remaining.contains(0)) {
          unsubscribe(sourceQueue)
          null
        } else current
      },
    )

  def removeTracker(sourceQueue: String): Unit =
    trackers.compute(
      sourceQueue,
      (_, _) => {
        unsubscribe(sourceQueue)
        null
      },
    )

  /** Runs under the lock of the queue's tracker: a new consumer that starts before the old one is cancelled would share the
    * replies with it.
    */
  private def unsubscribe(sourceQueue: String): Unit = {
    pendingCounts.remove(sourceQueue)
    Option(consumerEntries.remove(sourceQueue)).foreach(closeConsumers)
  }

  def close(): Unit = {
    import scala.jdk.CollectionConverters._
    consumerEntries.values().asScala.foreach(closeConsumers)
    consumerEntries.clear()
    trackers.clear()
  }

  private def closeConsumers(entries: Iterable[(Channel, String)]): Unit =
    entries.foreach { case (channel, tag) =>
      Try(channel.basicCancel(tag)).recover { case e =>
        logger.debug(s"Failed to cancel consumer $tag: ${e.getMessage}")
      }
      Try(channel.close()).recover { case e =>
        logger.debug(s"Failed to close channel for consumer $tag: ${e.getMessage}")
      }
    }
}
