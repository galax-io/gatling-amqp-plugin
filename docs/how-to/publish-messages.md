# How to publish AMQP messages and enforce broker confirms

Send fire-and-forget messages to queues or exchanges, attach dynamic headers and properties, and optionally wait for broker publisher confirms. For the complete list of properties and delivery modes, see the [properties, matchers, and checks reference](../reference/checks-and-properties.md).

## Choose a target and payload type

Use `queueExchange` to route directly via the default exchange (`""`), or `directExchange` / `topicExchange` to publish to a named exchange with a routing key.

### Scala

```scala
// Publish JSON text to a queue
val publishQueue = amqp("publish-order").publish
  .queueExchange("orders.queue")
  .textMessage("""{"orderId": "#{orderId}"}""")
  .contentType("application/json")
  .messageId("#{orderId}")
  .header("x-trace-id", "#{traceId}")

// Publish raw bytes to a topic exchange
val publishTopic = amqp("publish-event").publish
  .topicExchange("events.exchange", "orders.#{region}")
  .bytesMessage(session => session("rawBody").as[Array[Byte]])
  .headers("source" -> "gatling", "region" -> "#{region}")
```

### Java / Kotlin

In Java and Kotlin, pass an EL string to `bytesMessage("#{rawBody}")` when reading `byte[]` from the Gatling session, or pass a static `byte[]`:

```java
var publishDirect = amqp("publish-direct")
    .publish()
    .directExchange("orders.exchange", "orders.created")
    .bytesMessage("#{rawBody}")
    .contentType("application/octet-stream")
    .headers(Map.of("source", "gatling"));
```

If you need a non-default charset for `textMessage`, pass it as the second argument: `.textMessage(payload, StandardCharsets.UTF_8)`.

## Enable persistent delivery and publisher confirms

- Call `.usePersistentDeliveryMode` (`.usePersistentDeliveryMode()` in Java/Kotlin) on `AmqpProtocolBuilder` when messages must be written with AMQP delivery mode `2`.
- Call `.usePublisherConfirms` (`.usePublisherConfirms()` in Java/Kotlin) on `AmqpProtocolBuilder` when the test must wait for broker acknowledgements before reporting `OK`:

```scala
val amqpConf = amqp
  .connectionFactory(cf)
  .usePersistentDeliveryMode
  .usePublisherConfirms
```

`usePublisherConfirms` is deprecated since `1.5.0` and has no replacement in `1.x`, so keep using it; see [Deprecated API](../reference/compatibility-and-dependencies.md#deprecated-api).

With publisher confirms enabled, each publish waits up to 5000 ms (`waitForConfirmsOrDie`). If confirmation times out or the broker nacks or closes the channel, Gatling records the request as `KO` and marks the user session as failed.

## Suppress statistics for setup traffic

If a publish step seeds test state rather than measuring target load, append `.silent` (`.silent()` in Java/Kotlin) to omit it from Gatling response statistics:

```scala
amqp("seed-data").publish
  .queueExchange("orders.queue")
  .textMessage("seed")
  .silent
```
