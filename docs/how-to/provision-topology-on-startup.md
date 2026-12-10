# How to declare and bind queues and exchanges before a test starts

Declare queues, exchanges, and bindings on `AmqpProtocolBuilder` so Gatling creates the required RabbitMQ topology once when initializing the protocol components. For constructor signatures and parameter defaults, see the [Scala DSL reference](../reference/scala-dsl.md) and [Java & Kotlin API reference](../reference/java-kotlin-api.md).

## Declare queues and exchanges on the request connection

### Scala

```scala
import com.rabbitmq.client.BuiltinExchangeType
import io.gatling.core.Predef._
import org.galaxio.gatling.amqp.Predef._

val ordersExchange = exchange("orders.exchange", BuiltinExchangeType.TOPIC, durable = true, autoDelete = false)
val ordersQueue    = queue("orders.queue", durable = true, exclusive = false, autoDelete = false)

val amqpConf = amqp
  .connectionFactory(cf)
  .declare(ordersExchange)
  .declare(ordersQueue)
  .bindQueue(ordersQueue, ordersExchange, "orders.created")
```

To pass RabbitMQ binding arguments (for example, `x-match` for headers exchanges), pass `args = Map("x-match" -> "all")` as the fourth parameter to `bindQueue`.

### Java

Construct `AmqpQueue` and `AmqpExchange` explicitly and pass `Map.of()` (or a populated `Map<String, Object>`) to `bindQueue`:

```java
import com.rabbitmq.client.BuiltinExchangeType;
import org.galaxio.gatling.amqp.javaapi.protocol.AmqpExchange;
import org.galaxio.gatling.amqp.javaapi.protocol.AmqpQueue;
import java.util.Map;

var ordersExchange = new AmqpExchange("orders.exchange", BuiltinExchangeType.TOPIC, true, false, Map.of());
var ordersQueue    = new AmqpQueue("orders.queue", true, false, false, Map.of());

var amqpConf = amqp()
    .connectionFactory(cf)
    .declare(ordersExchange)
    .declare(ordersQueue)
    .bindQueue(ordersQueue, ordersExchange, "orders.created", Map.of());
```

### Kotlin

```kotlin
import com.rabbitmq.client.BuiltinExchangeType
import org.galaxio.gatling.amqp.javaapi.protocol.*

val ordersExchange = AmqpExchange("orders.exchange", BuiltinExchangeType.TOPIC, true, false, mapOf())
val ordersQueue    = AmqpQueue("orders.queue", true, false, false, mapOf())

val amqpConf = amqp()
    .connectionFactory(cf)
    .declare(ordersExchange)
    .declare(ordersQueue)
    .bindQueue(ordersQueue, ordersExchange, "orders.created", mapOf())
```

## Declare reply topology when using a separate reply broker

When `.connectionFactory(publishCf, replyCf)` points to two different brokers, declarations made with `.declare(...)` and `.bindQueue(...)` run only on `publishCf`. To provision queues or exchanges on `replyCf`, call `.replyDeclare(...)` and `.replyBindQueue(...)`:

```scala
val replyQueue = queue("orders.replies", durable = true, exclusive = false, autoDelete = false)

val amqpConf = amqp
  .connectionFactory(publishCf, replyCf)
  .declare(ordersQueue)
  .replyDeclare(replyQueue)
```

If any declaration fails at startup (for example, mismatched durability flags against an existing broker queue), Gatling aborts protocol initialization and propagates the broker exception.
