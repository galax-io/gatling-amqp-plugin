# Your first AMQP request-reply simulation with checks

In this tutorial we will build a Scala request-reply simulation, start a local Python echo responder, and verify that Gatling correlates the response and checks its JSON body.

## Before we start

We need Docker, Python 3 with the `pika` package installed (`pip install pika`), and an sbt Gatling project with `gatling-amqp-plugin` configured. We start from the environment set up in [Your first AMQP publish simulation in Scala](first-publish-simulation-scala.md).

## 1. Start RabbitMQ

We start RabbitMQ on localhost:

```bash
docker run -d --name gatling-rabbit \
  -p 5672:5672 -p 15672:15672 \
  rabbitmq:4.1.8-management
```

We wait until `http://localhost:15672` responds (username `guest`, password `guest`).

## 2. Declare the request and reply queues

We create `request-queue` and `reply-queue` inside the container:

```bash
docker exec gatling-rabbit rabbitmqadmin declare queue name=request-queue durable=false
docker exec gatling-rabbit rabbitmqadmin declare queue name=reply-queue durable=false
```

Each command prints `queue declared`.

## 3. Start an echo consumer

In a separate terminal, we run a responder that reads each message from `request-queue` and publishes a reply to `reply-queue` copying `message_id`:

```bash
python3 -c "
import pika
conn = pika.BlockingConnection(pika.ConnectionParameters('localhost'))
ch = conn.channel()
def on_msg(channel, method, props, body):
    ch.basic_publish(exchange='', routing_key=props.reply_to,
                     properties=pika.BasicProperties(message_id=props.message_id, content_type='application/json'),
                     body=body)
    ch.basic_ack(delivery_tag=method.delivery_tag)
    print(f'Replied to {props.reply_to} with message_id={props.message_id}')
ch.basic_consume(queue='request-queue', on_message_callback=on_msg)
print('Waiting for messages on request-queue...')
ch.start_consuming()
"
```

We see `Waiting for messages on request-queue...` printed in that terminal. Notice that our responder copies `props.message_id` because `matchByMessageId` correlates replies by `messageId`—see [About message correlation and action lifecycle](../explanation/message-correlation-and-lifecycle.md).

## 4. Create the request-reply simulation

In `src/test/scala/AmqpRequestReplyTutorial.scala`, we configure `.replyTimeout(10000)` and `.matchByMessageId`, send one request with `.messageId("req-1")` and `.replyTo("reply-queue")`, and check the JSON reply:

```scala
import io.gatling.core.Predef._
import org.galaxio.gatling.amqp.Predef._

class AmqpRequestReplyTutorial extends Simulation {

  val amqpConf = amqp
    .connectionFactory(
      rabbitmq
        .host("localhost")
        .port(5672)
        .username("guest")
        .password("guest")
        .vhost("/")
    )
    .replyTimeout(10000)
    .consumerThreadsCount(2)
    .matchByMessageId

  val scn = scenario("AMQP Request-Reply Tutorial")
    .exec(
      amqp("rpc-ping").requestReply
        .queueExchange("request-queue")
        .replyExchange("reply-queue")
        .textMessage("""{"action": "ping"}""")
        .contentType("application/json")
        .messageId("req-1")
        .replyTo("reply-queue")
        .check(
          bodyString.exists,
          jsonPath("$.action").is("ping")
        )
    )

  setUp(scn.inject(atOnceUsers(1))).protocols(amqpConf)
}
```

## 5. Run the simulation and observe the round-trip

We run the simulation with sbt:

```bash
sbt "Gatling / testOnly AmqpRequestReplyTutorial"
```

In the echo consumer terminal, we see:

```text
Replied to reply-queue with message_id=req-1
```

In the sbt terminal, Gatling prints its report showing `rpc-ping` with `OK=1` and `KO=0`. If `rpc-ping` fails with `Reply timeout after ...`, we check that the echo consumer is still running and setting `message_id=props.message_id`.

## 6. Clean up

We stop the Python consumer with `Ctrl+C` and remove the RabbitMQ container:

```bash
docker rm -f gatling-rabbit
```
