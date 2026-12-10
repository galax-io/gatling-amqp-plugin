# Your first AMQP publish simulation in Kotlin

In this tutorial we will start a local RabbitMQ broker, write a Kotlin Gatling simulation that publishes a JSON message, and verify that the message lands in the queue.

## Before we start

We need Docker and a Kotlin Gatling Gradle project (JDK `17` or newer) with `gatling-amqp-plugin` configured. If we have not added the dependency yet, we follow [How to add gatling-amqp-plugin to a Gatling build](../how-to/add-plugin-to-project.md) first.

## 1. Start RabbitMQ

In a terminal, we start a local RabbitMQ container:

```bash
docker run -d --name gatling-rabbit \
  -p 5672:5672 -p 15672:15672 \
  rabbitmq:4.1.8-management
```

We open `http://localhost:15672` and sign in with `guest` / `guest` to confirm the broker is running.

## 2. Create the Kotlin simulation

In `src/test/kotlin/AmqpPublishKotlinTutorial.kt`, we import the Java API DSL and protocol types, declare `test-queue`, and send one message:

```kotlin
import io.gatling.javaapi.core.CoreDsl.*
import io.gatling.javaapi.core.ScenarioBuilder
import io.gatling.javaapi.core.Simulation
import org.galaxio.gatling.amqp.javaapi.AmqpDsl.*
import org.galaxio.gatling.amqp.javaapi.protocol.*

class AmqpPublishKotlinTutorial : Simulation() {

    val amqpConf: AmqpProtocolBuilder = amqp()
        .connectionFactory(
            rabbitmq()
                .host("localhost")
                .port(5672)
                .username("guest")
                .password("guest")
                .vhost("/")
                .build(),
        )
        .usePersistentDeliveryMode()
        .declare(AmqpQueue("test-queue", false, false, false, mapOf()))

    val scn: ScenarioBuilder = scenario("AMQP Publish Kotlin Tutorial")
        .exec(
            amqp("publish-hello")
                .publish()
                .queueExchange("test-queue")
                .textMessage("""{"msg": "hello"}""")
                .contentType("application/json"),
        )

    init {
        setUp(scn.injectOpen(atOnceUsers(1))).protocols(amqpConf)
    }
}
```

Kotlin simulations use the `org.galaxio.gatling.amqp.javaapi` facade—see the [Java & Kotlin API reference](../reference/java-kotlin-api.md) for Kotlin-specific syntax rules such as escaping `` `is` `` in checks.

## 3. Run the simulation

We execute the simulation with Gradle:

```bash
./gradlew gatlingRun-AmqpPublishKotlinTutorial
```

When Gatling finishes, the summary table reports `publish-hello` with `OK=1` and `KO=0`.

## 4. Inspect the queue

We check the message inside RabbitMQ:

```bash
docker exec gatling-rabbit rabbitmqadmin get queue=test-queue count=10
```

The command output shows our JSON payload `{"msg": "hello"}` in `test-queue`.

## 5. Clean up

We stop and remove the RabbitMQ container:

```bash
docker rm -f gatling-rabbit
```
