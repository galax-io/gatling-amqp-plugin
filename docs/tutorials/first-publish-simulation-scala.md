# Your first AMQP publish simulation in Scala

In this tutorial we will run a local RabbitMQ broker, send a JSON message from a Scala Gatling simulation, and verify that the message arrives in the target queue.

## Before we start

We need Docker and an sbt Gatling project (Scala `2.13`, JDK `17` or newer) with `gatling-amqp-plugin` added to `build.sbt`. If we have not added the dependency yet, we follow [How to add gatling-amqp-plugin to a Gatling build](../how-to/add-plugin-to-project.md) first.

## 1. Start RabbitMQ

In a terminal, we start a single RabbitMQ container with the management plugin enabled:

```bash
docker run -d --name gatling-rabbit \
  -p 5672:5672 -p 15672:15672 \
  rabbitmq:4.1.8-management
```

Docker prints the container ID and exits. We open `http://localhost:15672` in a browser and sign in with username `guest` and password `guest` to confirm the RabbitMQ management interface loads.

## 2. Create the simulation file

In `src/test/scala/AmqpPublishTutorial.scala`, we create a simulation that declares `test-queue` on startup and publishes one JSON message:

```scala
import io.gatling.core.Predef._
import org.galaxio.gatling.amqp.Predef._

class AmqpPublishTutorial extends Simulation {

  val amqpConf = amqp
    .connectionFactory(
      rabbitmq
        .host("localhost")
        .port(5672)
        .username("guest")
        .password("guest")
        .vhost("/")
    )
    .usePersistentDeliveryMode
    .declare(queue("test-queue", durable = false, exclusive = false, autoDelete = false))

  val scn = scenario("AMQP Publish Tutorial")
    .exec(
      amqp("publish-hello").publish
        .queueExchange("test-queue")
        .textMessage("""{"msg": "hello"}""")
        .contentType("application/json")
    )

  setUp(scn.inject(atOnceUsers(1))).protocols(amqpConf)
}
```

We call `.declare(queue(...))` so the plugin creates `test-queue` before sending—without an existing queue, RabbitMQ drops messages routed to the default exchange (see [About the architecture](../explanation/architecture.md)).

## 3. Run the simulation

We run the simulation with sbt:

```bash
sbt "Gatling / testOnly AmqpPublishTutorial"
```

When the run finishes, Gatling prints its summary table showing `publish-hello` with `OK=1` and `KO=0`.

## 4. Verify the message in RabbitMQ

We inspect the queue contents using `rabbitmqadmin` inside the running container:

```bash
docker exec gatling-rabbit rabbitmqadmin get queue=test-queue count=10
```

We see one message in `test-queue` whose payload is `{"msg": "hello"}` and whose `content_type` property is `application/json`. If the queue is empty, we check the simulation log to verify Gatling reported `OK=1` and no connection errors occurred.

## 5. Clean up

When we are finished, we stop and remove the tutorial container:

```bash
docker rm -f gatling-rabbit
```

Next, we can build a two-way simulation in [Your first AMQP request-reply simulation with checks](request-reply-with-checks.md).
