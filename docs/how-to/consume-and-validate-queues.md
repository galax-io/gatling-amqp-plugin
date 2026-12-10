# How to consume queued messages, validate payloads, and run local examples

Pull messages from a queue with `consume`, verify payloads with Gatling checks, and run the repository's local RabbitMQ examples and test suites.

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

For the full list of supported checks (`bodyString`, `bodyBytes`, `substring`, `jsonPath`, `jmesPath`, `xpath`, `responseCode`, `simpleCheck`, `checkIf`), see the [checks reference](../reference/checks-and-properties.md#checks).

## Run local RabbitMQ brokers and repository tests

Start the two-broker RabbitMQ environment defined in `docker-compose.yaml` (`rabbit1` on port `5672` / UI `15672`, `rabbit2` on port `5673` / UI `15673`, image `rabbitmq:4.1.8-management`):

```bash
docker-compose up -d
```

Then run verification commands from the repository root (requires JDK 17+ and sbt `2.0.12`):

```bash
# Check formatting
sbt scalafmtCheckAll scalafmtSbtCheck

# Compile and run unit tests (Testcontainers specs tagged DockerTest require Docker)
sbt clean compile test

# Run binary compatibility check
sbt mimaReportBinaryIssues

# Run the Gatling example simulation against localhost:5672 (expects user/pass rabbitmq/rabbitmq)
sbt "Gatling / testOnly org.galaxio.gatling.amqp.examples.AmqpGatlingTest"
```

CI configures its RabbitMQ service with `RABBITMQ_DEFAULT_USER: rabbitmq` and `RABBITMQ_DEFAULT_PASS: rabbitmq` for `AmqpGatlingTest`. If running `AmqpGatlingTest` against `docker-compose.yaml` (which starts with default `guest`/`guest`), create the `rabbitmq` user first or point a local simulation at `guest`/`guest`.
