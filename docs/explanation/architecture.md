# About the architecture

Why `gatling-amqp-plugin` is structured as an in-process Gatling protocol with pooled RabbitMQ channels, a thin Java facade, and separate request and reply pools.

## System context

`gatling-amqp-plugin` is a library loaded into a Gatling simulation rather than a standalone daemon or proxy. Performance engineers write simulations in Scala, Java, or Kotlin against the plugin's DSL, and Gatling executes those scenarios on its Netty/actor runtime while talking directly to one or two RabbitMQ brokers over AMQP 0-9-1 (`com.rabbitmq:amqp-client`).

```mermaid
C4Context
  title System Context — gatling-amqp-plugin
  Person(engineer, "Performance Engineer", "Authors and runs Scala, Java, or Kotlin load simulations")
  System(plugin, "gatling-amqp-plugin", "Gatling AMQP protocol library running inside the Gatling JVM process")
  System_Ext(gatling, "Gatling Runtime", "Drives virtual users, sessions, checks, and stats reporting")
  System_Ext(requestBroker, "Request RabbitMQ Broker", "Receives published messages and serves direct consume polls")
  System_Ext(replyBroker, "Reply RabbitMQ Broker", "Delivers asynchronous request-reply responses (may be the same broker)")
  Rel(engineer, gatling, "Runs simulations with")
  Rel(gatling, plugin, "Initializes protocol and executes AMQP actions via")
  Rel(plugin, requestBroker, "Publishes messages, declares topology, and polls queues", "AMQP 0-9-1")
  Rel(plugin, replyBroker, "Consumes reply queues and tracks responses", "AMQP 0-9-1")
```

Because the plugin executes inside the host Gatling JVM, `gatling-core` and `gatling-core-java` are declared as `Provided` dependencies. Keeping Gatling out of the plugin's transitive classpath prevents version collisions with the user's own Gatling runner and lets the same plugin artifact serve sbt, Gradle, and Maven builds.

## Why Scala core and thin Java facade stay separate

The protocol engine, builders, actions, checks, and RabbitMQ client wrappers live in Scala (`org.galaxio.gatling.amqp.*`) to integrate directly with Gatling's core `Protocol`, `ActionBuilder`, `CheckBuilder`, and `Validation` types. Java and Kotlin users, however, use Gatling's `io.gatling.javaapi.core` types, which cannot rely on Scala implicit conversions or default parameter values.

Rather than duplicating protocol logic across two implementations, `org.galaxio.gatling.amqp.javaapi` acts as a thin delegation layer. Each Java builder holds the underlying Scala builder and converts Java collections, lambdas, and `CheckBuilder` objects into their Scala equivalents before returning an `ActionBuilder` or `Protocol`. Keeping all state transitions and broker interactions in one codebase ensures that a fix to channel handling, checks, or delivery modes applies identically to Scala, Java, and Kotlin simulations.

Where the two APIs differ syntactically—such as explicit `.build()` / `.protocol()` boundaries, `AmqpQueue` / `AmqpExchange` value classes without default arguments, or `amqp(name).consume(queueName)` taking the queue name directly—the difference reflects Java's lack of implicit conversions and named default parameters rather than separate runtime behavior.

## Why request and reply connections are split

`AmqpProtocol.newComponents` constructs two distinct `AmqpConnectionPool` instances—`requestPool` and `replyPool`—even when the user supplies a single `ConnectionFactory`. Separating them isolates outbound publishing load from inbound reply consumption. A burst of publishes or publisher-confirm waits on the request connection does not starve consumer channels listening on reply queues, and when a system under test spans two brokers, the user can pass a dedicated `replyConnectionFactory` without changing any scenario code.

This separation also explains why `initActions` and `replyInitActions` exist as distinct hooks on the protocol builder: topology declared for publishing runs on `requestPool`, whereas topology needed only on a secondary reply broker runs on `replyPool`.

## Why channels are pooled rather than opened per action

Creating and closing an AMQP channel for every virtual-user request adds round-trip broker overhead and quickly exhausts `requestedChannelMax` under load. Instead, `AmqpConnectionPool` wraps a single RabbitMQ `Connection` per pool with an Apache Commons Pool2 `GenericObjectPool[Channel]` (`AmqpChannelFactory`).

`GenericObjectPool` is configured with `testOnBorrow = true`, `testOnReturn = true`, idle eviction checks every 30 seconds, and a minimum evictable idle duration of 5 minutes. Every channel returned from `publish` or `consume` is checked with `isOpen` and invalidated immediately if the broker closed it (for example, on `AlreadyClosedException` or `ShutdownSignalException`), preventing poisoned channels from breaking subsequent virtual users. On Gatling shutdown, `AmqpProtocol` registers termination hooks on the actor system to close `trackerPool`, `replyPool`, and `requestPool` cleanly.

If you need concrete method signatures or configuration defaults, see the [Scala DSL reference](../reference/scala-dsl.md) and [Java & Kotlin API reference](../reference/java-kotlin-api.md).
