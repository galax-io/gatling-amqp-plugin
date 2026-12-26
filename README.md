# Gatling AMQP Plugin

[![CI](https://github.com/galax-io/gatling-amqp-plugin/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/galax-io/gatling-amqp-plugin/actions/workflows/ci.yml)
[![Maven Central](https://img.shields.io/maven-central/v/org.galaxio/gatling-amqp-plugin_2.13.svg?color=success)](https://search.maven.org/search?q=org.galaxio.gatling.amqp-plugin)
[![codecov](https://codecov.io/github/galax-io/gatling-amqp-plugin/coverage.svg?branch=main)](https://codecov.io/github/galax-io/gatling-amqp-plugin?branch=main)
[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](https://www.apache.org/licenses/LICENSE-2.0)
[![Scala Steward badge](https://img.shields.io/badge/Scala_Steward-helping-blue.svg?style=flat&logo=data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAA4AAAAQCAMAAAARSr4IAAAAVFBMVEUAAACHjojlOy5NWlrKzcYRKjGFjIbp293YycuLa3pYY2LSqql4f3pCUFTgSjNodYRmcXUsPD/NTTbjRS+2jomhgnzNc223cGvZS0HaSD0XLjbaSjElhIr+AAAAAXRSTlMAQObYZgAAAHlJREFUCNdNyosOwyAIhWHAQS1Vt7a77/3fcxxdmv0xwmckutAR1nkm4ggbyEcg/wWmlGLDAA3oL50xi6fk5ffZ3E2E3QfZDCcCN2YtbEWZt+Drc6u6rlqv7Uk0LdKqqr5rk2UCRXOk0vmQKGfc94nOJyQjouF9H/wCc9gECEYfONoAAAAASUVORK5CYII=)](https://scala-steward.org)

AMQP 0-9-1 protocol plugin for the [Gatling](https://gatling.io/) load-testing framework. Supports RabbitMQ with `publish`, `requestReply`, and `consume` actions, Apache Commons Pool channel pooling, and Scala, Java, and Kotlin DSLs.

## Documentation

Full documentation lives in the [Documentation Home](docs/README.md), organized into four sections:

- **[Tutorials](docs/tutorials/README.md)** — step-by-step lessons for running a local RabbitMQ broker and writing your first Scala, Java, or Kotlin simulations.
- **[How-to guides](docs/how-to/README.md)** — goal-oriented recipes for build setup, TLS/recovery configuration, startup topology declarations, publisher confirms, request-reply correlation, and queue consumption.
- **[Reference](docs/reference/README.md)** — exact signatures, options, message properties, checks, and build/dependency compatibility matrices.
- **[Explanation](docs/explanation/README.md)** — architectural context, connection and channel pooling design, and request-reply/consume trade-offs.

## Compatibility

| Plugin Version | Gatling | Scala | Java | sbt |
|---|---|---|---|---|
| 1.4.0 (latest) | 3.13.x (`3.13.5`) | 2.13 (`2.13.18`) | 17+ | 2.0.12 |

See [Compatibility and Dependencies Reference](docs/reference/compatibility-and-dependencies.md) for full dependency versions and binary compatibility notes.

## Installation

### Scala (sbt)

```scala
libraryDependencies += "org.galaxio" %% "gatling-amqp-plugin" % "1.4.0" % Test
```

### Java / Kotlin (Gradle Kotlin DSL)

```kotlin
dependencies {
    gatling("org.galaxio:gatling-amqp-plugin_2.13:1.4.0")
}
```

### Maven

```xml
<dependency>
  <groupId>org.galaxio</groupId>
  <artifactId>gatling-amqp-plugin_2.13</artifactId>
  <version>1.4.0</version>
  <scope>test</scope>
</dependency>
```

## Quick Start

Start a local RabbitMQ instance (`rabbitmq:4.1.8-management`):

```bash
docker run -d --name gatling-rabbit \
  -p 5672:5672 -p 15672:15672 \
  rabbitmq:4.1.8-management
```

Minimal Scala simulation declaring a queue and publishing a JSON message:

```scala
import io.gatling.core.Predef._
import org.galaxio.gatling.amqp.Predef._

class AmqpSimulation extends Simulation {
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

  val scn = scenario("AMQP Publish")
    .exec(
      amqp("publish").publish
        .queueExchange("test-queue")
        .textMessage("""{"msg": "hello"}""")
        .contentType("application/json")
    )

  setUp(scn.inject(atOnceUsers(1))).protocols(amqpConf)
}
```

The `rabbitmq` builder above is deprecated since `1.5.0`; see [Deprecated API](docs/reference/compatibility-and-dependencies.md#deprecated-api) for it and the other deprecated methods.

For full walkthroughs in Scala, Java, and Kotlin (including request-reply), see [Tutorials](docs/tutorials/README.md).

## Key Defaults

- **Delivery mode:** non-persistent (`1`) unless `.usePersistentDeliveryMode` (`2`) is set.
- **Reply matcher:** `MessageIdMessageMatcher` (matches by `messageId`) unless `.matchByCorrelationId` or `.matchByMessage(...)` is configured.
- **Channel pool size:** `16` channels per pool (`channelPoolSize`).
- **Consumer threads:** `1` (`consumerThreadsCount`).
- **Consume timeout:** `5000` ms (`ConsumeAttributes.timeout`).
- **Reply timeout:** disabled (`None` / `0` ms) unless configured via `.replyTimeout(millis)`.

See the [Scala DSL Reference](docs/reference/scala-dsl.md) and [Java & Kotlin API Reference](docs/reference/java-kotlin-api.md) for all options.

## Examples

### Scala

- [AmqpGatlingTest](src/test/scala/org/galaxio/gatling/amqp/examples/AmqpGatlingTest.scala)
- [Publish](src/test/scala/org/galaxio/gatling/amqp/examples/PublishExample.scala)
- [Request-Reply](src/test/scala/org/galaxio/gatling/amqp/examples/RequestReplyExample.scala)
- [Two Brokers](src/test/scala/org/galaxio/gatling/amqp/examples/RequestReplyTwoBrokerExample.scala)
- [Custom Matching](src/test/scala/org/galaxio/gatling/amqp/examples/RequestReplyWithOwnMatchingExample.scala)

### Java

- [Consume](src/test/java/org/galaxio/gatling/amqp/javaapi/examples/ConsumeExample.java)
- [Publish](src/test/java/org/galaxio/gatling/amqp/javaapi/examples/PublishExample.java)
- [Request-Reply](src/test/java/org/galaxio/gatling/amqp/javaapi/examples/RequestReplyExample.java)
- [Two Brokers](src/test/java/org/galaxio/gatling/amqp/javaapi/examples/RequestReplyTwoBrokerExample.java)
- [Custom Matching](src/test/java/org/galaxio/gatling/amqp/javaapi/examples/RequestReplyWithOwnMatchingExample.java)

### Kotlin

> **Note:** Kotlin examples use the Java API facade and are provided as reference. They are not compiled by `build.sbt` (no Kotlin compiler plugin is configured).

- [Publish](src/test/kotlin/org/galaxio/gatling/amqp/javaapi/examples/PublishExample.kt)
- [Request-Reply](src/test/kotlin/org/galaxio/gatling/amqp/javaapi/examples/RequestReplyExample.kt)
- [Custom Matching](src/test/kotlin/org/galaxio/gatling/amqp/javaapi/examples/RequestReplyWithOwnMatchingExample.kt)
- [Two Brokers](src/test/kotlin/org/galaxio/gatling/amqp/javaapi/examples/RequestReplyTwoBrokerExample.kt)

## Contributing

The build runs on sbt `2.1.4` (pinned in `project/build.properties`), which requires JDK 17 or newer. Published artifacts target Scala `2.13.18`.

```bash
# Check formatting
sbt scalafmtCheckAll scalafmtSbtCheck

# Format code
sbt scalafmtAll scalafmtSbt

# Compile
sbt clean compile

# Run unit tests (specs tagged DockerTest require Docker)
sbt test

# Start local RabbitMQ brokers from docker-compose.yaml (default user/pass guest/guest)
docker-compose up -d

# Run integration simulation (requires RabbitMQ on localhost:5672 with user/pass rabbitmq/rabbitmq)
sbt "Gatling / testOnly org.galaxio.gatling.amqp.examples.AmqpGatlingTest"

# Run the specs that need no Docker
sbt "testOnly * -- -l org.galaxio.gatling.amqp.tags.DockerTest"

# Check binary compatibility and coverage
sbt mimaReportBinaryIssues
sbt coverage test coverageReport coverageOff

# Run the shell suites
rc=0; for t in scripts/*_test.sh .githooks/*_test.sh; do bash "$t" || rc=1; done; [ "$rc" = 0 ]
```

Turn the hooks on once per clone: `brew install lefthook sbt ktlint shfmt`, then `scripts/install-hooks.sh`. The commit hook runs the jobs of `lefthook.yml`, and CI checks the same.

## License

Apache License 2.0. See [LICENSE](LICENSE) for details.
