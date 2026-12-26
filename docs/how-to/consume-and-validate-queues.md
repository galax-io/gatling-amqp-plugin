# How to consume queued messages and validate payloads

Pull messages from a queue with `consume` and verify payloads with Gatling checks.

## Consume messages from a queue

Use `consume` when a scenario needs to drain or inspect a queue directly rather than correlate a request-reply pair. Notice the DSL difference between Scala and Java/Kotlin:

### Scala

```scala
val consumeStep = amqp("consume-audit").consume
  .queue("audit.queue")
  .timeout(5000)
  .check(
    jsonPath("$.status").is("ok"),
    jsonPath("$.id").saveAs("auditId"),
  )
```

### Java

```java
var consumeStep = amqp("consume-audit")
    .consume("audit.queue")
    .timeout(5000L)
    .check(
        jsonPath("$.status").is("ok"),
        jsonPath("$.id").saveAs("auditId")
    );
```

### Kotlin

Escape `.is(...)` with backticks in Kotlin:

```kotlin
val consumeStep = amqp("consume-audit")
    .consume("audit.queue")
    .timeout(5000L)
    .check(
        jsonPath("$.status").`is`("ok"),
        jsonPath("$.id").saveAs("auditId"),
    )
```

For the full list of supported checks (`bodyString`, `bodyBytes`, `substring`, `jsonPath`, `jmesPath`, `xpath`, `simpleCheck`, `checkIf`), see the [checks reference](../reference/checks-and-properties.md#checks). `responseCode` is not populated on `consume` (it does not apply `responseTransform`), so `responseCode` checks always fail there.
