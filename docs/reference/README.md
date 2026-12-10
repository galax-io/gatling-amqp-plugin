# Reference

Technical specifications for the `gatling-amqp-plugin` public API, message properties, checks, and build compatibility.

## Language APIs

The plugin provides a native Scala DSL and a Java API facade that also serves Kotlin simulations:

- [Scala DSL Reference](scala-dsl.md) — `Predef`, `AmqpDsl`, connection factory and protocol builders, `publish`, `requestReply`, and `consume` builders, and implicit conversions.
- [Java & Kotlin API Reference](java-kotlin-api.md) — `org.galaxio.gatling.amqp.javaapi` classes, signatures, Java/Scala differences, and Kotlin usage notes.

## Properties, checks, and compatibility

Cross-cutting contracts covering AMQP message attributes, correlation strategies, response validation, and supported versions:

- [Message Properties, Matchers, and Checks Reference](checks-and-properties.md) — `AmqpMessageProperties`, `AmqpProtocolMessage`, `DeliveryMode`, `AmqpMessageMatcher`, `AmqpCheckSupport`, and `responseCode`.
- [Compatibility and Dependencies Reference](compatibility-and-dependencies.md) — Maven coordinates, Gatling/Scala/Java/sbt versions, runtime dependencies, binary compatibility, and historical release notes.
