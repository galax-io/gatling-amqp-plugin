# How to test request-reply AMQP flows

Send request messages, match asynchronous responses from a reply queue, transform replies if needed, and enforce reply timeouts. To understand why reply matching and timeouts behave this way, see [Message correlation and action lifecycle](../explanation/message-correlation-and-lifecycle.md).

## Choose a correlation strategy

Configure the matcher on `AmqpProtocolBuilder` to match how your consumer sets reply properties:

1. **Match by `messageId` (default):** set `.messageId(...)` on each outgoing request and have your consumer copy that value into the reply's `messageId`.

```scala
val amqpConf = amqp
  .connectionFactory(cf)
  .matchByMessageId
  .replyTimeout(30000)
```

2. **Match by generated `correlationId`:** use `.matchByCorrelationId` when your consumer echoes `correlationId` from request to reply. The plugin generates a UUID `correlationId` automatically for every request.

```scala
val amqpConf = amqp
  .connectionFactory(cf)
  .matchByCorrelationId
  .replyTimeout(30000)
```

3. **Match with a custom extractor:** use `.matchByMessage(...)` when correlation lives in another property, header, or payload field.

```scala
val amqpConf = amqp
  .connectionFactory(cf)
  .matchByMessage(msg => msg.amqpProperties.getHeaders.get("x-req-id").toString)
  .replyTimeout(30000)
```

Always call `.replyTimeout(millis)` on `AmqpProtocolBuilder` when testing request-reply flows; otherwise timeout scanning is disabled and unmatched requests wait indefinitely. The method is deprecated since `1.5.0` but has no replacement in `1.x`; see [Deprecated API](../reference/compatibility-and-dependencies.md#deprecated-api).

## Build the request-reply action

Specify the request destination (`queueExchange`, `directExchange`, or `topicExchange`), the reply queue via `.replyExchange(...)`, the payload, and one or more checks:

The `responseCode` check in these examples passes only if the protocol sets a response code with `.responseTransform(...)`, shown in the next section; AMQP itself provides none. Without the transform, remove that line or the request is `KO`.

### Scala

```scala
val rpcCall = amqp("rpc-quote").requestReply
  .topicExchange("quotes.exchange", "quote.request")
  .replyExchange("quotes.reply")
  .textMessage("""{"symbol": "#{symbol}"}""")
  .contentType("application/json")
  .messageId("#{msgId}")
  .check(
    jsonPath("$.price").exists,
    responseCode.notIn("500", "503"),
  )
```

### Java

```java
var rpcCall = amqp("rpc-quote")
    .requestReply()
    .topicExchange("quotes.exchange", "quote.request")
    .replyExchange("quotes.reply")
    .textMessage("{\"symbol\": \"#{symbol}\"}")
    .contentType("application/json")
    .messageId("#{msgId}")
    .check(
        jsonPath("$.price").exists(),
        responseCode().notIn("500", "503")
    );
```

### Kotlin

```kotlin
val rpcCall = amqp("rpc-quote")
    .requestReply()
    .topicExchange("quotes.exchange", "quote.request")
    .replyExchange("quotes.reply")
    .textMessage("""{"symbol": "#{symbol}"}""")
    .contentType("application/json")
    .messageId("#{msgId}")
    .check(
        jsonPath("$.price").exists(),
        responseCode().notIn("500", "503"),
    )
```

## Normalize or enrich replies before checks

If the broker payload or properties need preprocessing before Gatling checks evaluate them (for example, populating `responseCode` from a header or unwrapping an envelope), register `.responseTransform(...)` on `AmqpProtocolBuilder`:

```scala
val amqpConf = amqp
  .connectionFactory(cf)
  .replyTimeout(30000)
  .responseTransform { msg =>
    val status = Option(msg.amqpProperties.getHeaders.get("status")).map(_.toString)
    msg.copy(responseCode = status)
  }
```
