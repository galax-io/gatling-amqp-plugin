# Your first AMQP publish simulation in Java

In this tutorial we will start a local RabbitMQ broker, write a Java Gatling simulation that publishes a JSON message, and verify that the message arrives in the queue.

## Before we start

We need Docker and a Java Gatling project (Gradle or Maven, JDK `17` or newer) with `gatling-amqp-plugin` configured. If we have not added the dependency yet, we follow [How to add gatling-amqp-plugin to a Gatling build](../how-to/add-plugin-to-project.md) first.

## 1. Start RabbitMQ

In a terminal, we start a local RabbitMQ container:

```bash
docker run -d --name gatling-rabbit \
  -p 5672:5672 -p 15672:15672 \
  rabbitmq:4.1.8-management
```

Docker outputs the container ID. We open `http://localhost:15672` and sign in with `guest` / `guest` to confirm the broker is ready.

## 2. Create the Java simulation

In `src/test/java/AmqpPublishJavaTutorial.java`, we define the protocol, declare `test-queue`, and send one message:

```java
import static io.gatling.javaapi.core.CoreDsl.*;
import static org.galaxio.gatling.amqp.javaapi.AmqpDsl.*;

import io.gatling.javaapi.core.ScenarioBuilder;
import io.gatling.javaapi.core.Simulation;
import java.util.Map;
import org.galaxio.gatling.amqp.javaapi.protocol.AmqpProtocolBuilder;
import org.galaxio.gatling.amqp.javaapi.protocol.AmqpQueue;

public class AmqpPublishJavaTutorial extends Simulation {

  AmqpProtocolBuilder amqpConf = amqp()
      .connectionFactory(
          rabbitmq()
              .host("localhost")
              .port(5672)
              .username("guest")
              .password("guest")
              .vhost("/")
              .build()
      )
      .usePersistentDeliveryMode()
      .declare(new AmqpQueue("test-queue", false, false, false, Map.of()));

  ScenarioBuilder scn = scenario("AMQP Publish Java Tutorial")
      .exec(
          amqp("publish-hello")
              .publish()
              .queueExchange("test-queue")
              .textMessage("{\"msg\": \"hello\"}")
              .contentType("application/json")
      );

  {
    setUp(scn.injectOpen(atOnceUsers(1))).protocols(amqpConf);
  }
}
```

Notice that in Java we call `.build()` on `rabbitmq()...` and instantiate `new AmqpQueue(...)` with all five arguments explicitly—see the [Java & Kotlin API reference](../reference/java-kotlin-api.md) for why the Java facade stays explicit.

## 3. Run the simulation

We execute the simulation using our project's Gatling runner (for example, `./gradlew gatlingRun-AmqpPublishJavaTutorial` or `mvn gatling:test -Dgatling.simulationClass=AmqpPublishJavaTutorial`).

When the run completes, Gatling prints its report table with `publish-hello` showing `OK=1` and `KO=0`.

## 4. Inspect the queue

We verify the message reached RabbitMQ:

```bash
docker exec gatling-rabbit rabbitmqadmin get queue=test-queue count=10
```

We see one message in the output with payload `{"msg": "hello"}` and `content_type` set to `application/json`.

## 5. Clean up

We remove the container when done:

```bash
docker rm -f gatling-rabbit
```
