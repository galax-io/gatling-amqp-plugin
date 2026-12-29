package org.galaxio.gatling.amqp.examples.utils

import com.rabbitmq.client._

import java.nio.charset.StandardCharsets
import scala.util.Try

/** Simple RabbitMQClient which consumes messages from one broker and write them to other broker.
  */
object SimpleRabbitMQClient {
  private val readQueue = "readQueue"
  private val readPort  = 5672

  private val writeQueue = "writeQueue"
  private val writePort  = 5673

  private lazy val readConnection: Connection  = getConnection(readPort)
  private lazy val readChannel: Channel        = readConnection.createChannel()
  private lazy val writeConnection: Connection = getConnection(writePort)
  private lazy val writeChannel: Channel       = writeConnection.createChannel()

  val deliverCallback: DeliverCallback = { (_: String, message: Delivery) =>
    writeChannel.queueDeclare(writeQueue, true, false, false, null)
    writeChannel.basicPublish("", writeQueue, message.getProperties, "Message processed".getBytes(StandardCharsets.UTF_8))
  }

  val cancelCallback: CancelCallback = (_: String) => {}

  def readAndWrite(): String = {
    readChannel.queueDeclare(readQueue, true, false, false, null)
    readChannel.basicConsume(readQueue, true, deliverCallback, cancelCallback)
  }

  def tearDown(): Unit = {
    Try(readChannel.queueDelete(readQueue))
    Try(writeChannel.queueDelete(writeQueue))
    Try(readChannel.close())
    Try(writeChannel.close())
    Try(readConnection.close())
    Try(writeConnection.close())
  }

  def setup(): Unit = {
    readChannel.queueDeclare(readQueue, true, false, false, null)
    writeChannel.queueDeclare(writeQueue, true, false, false, null)
  }

  private def getConnection(port: Int): Connection = {
    val connectionFactory = new ConnectionFactory()
    connectionFactory.setHost("localhost")
    connectionFactory.setPort(port)
    connectionFactory.newConnection()
  }

}
