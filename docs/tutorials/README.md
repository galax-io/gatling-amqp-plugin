# Tutorials

These step-by-step lessons guide you through running RabbitMQ locally, writing a working Gatling AMQP simulation from scratch, and observing the output in the broker and Gatling report.

The lessons use the `rabbitmq` connection builder and, for request-reply, `replyTimeout`. Both work in `1.4.0` and are deprecated since `1.5.0`; see [Deprecated API](../reference/compatibility-and-dependencies.md#deprecated-api).

## Publishing your first message

Pick the tutorial for the language your Gatling project uses; each guide follows a single path from starting RabbitMQ to inspecting the delivered message:

- [Your first AMQP publish simulation in Scala](first-publish-simulation-scala.md) — run RabbitMQ in Docker, declare a queue in Scala, publish a JSON payload, and verify it with `rabbitmqadmin`.
- [Your first AMQP publish simulation in Java](first-publish-simulation-java.md) — set up a Java `Simulation` using `org.galaxio.gatling.amqp.javaapi`, publish a JSON message, and verify delivery.
- [Your first AMQP publish simulation in Kotlin](first-publish-simulation-kotlin.md) — write a Kotlin `Simulation` against the Java API facade and verify the queued message.

## Building a request-reply flow

Once you have published a message, move on to two-way messaging with response assertions:

- [Your first AMQP request-reply simulation with checks](request-reply-with-checks.md) — launch a local Python echo responder, correlate replies by `messageId`, and validate the JSON response body.
