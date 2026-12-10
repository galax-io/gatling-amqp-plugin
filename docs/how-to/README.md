# How-to guides

Goal-oriented recipes for configuring `gatling-amqp-plugin` in real load-testing projects. For exact signatures and full parameter lists, see [Reference](../reference/README.md).

## Project setup and broker connectivity

These guides cover adding the plugin to your build tool, securing broker connections, and provisioning RabbitMQ topology before virtual users start:

- [How to add gatling-amqp-plugin to a Gatling build](add-plugin-to-project.md) — add the dependency in sbt, Gradle Kotlin DSL, or Maven and import the DSL.
- [How to connect to RabbitMQ with TLS, recovery, and separate reply brokers](connect-to-rabbitmq.md) — configure connection recovery, heartbeats, TLS, channel pool size, and dual-broker setups.
- [How to declare and bind queues and exchanges before a test starts](provision-topology-on-startup.md) — declare and bind queues and exchanges on request and reply connections at startup.

## Messaging patterns and local verification

Use these guides when authoring publish, request-reply, or consume steps and running the repository's local tests:

- [How to publish AMQP messages and enforce broker confirms](publish-messages.md) — send text or byte payloads, attach dynamic headers, and enable publisher confirms.
- [How to test request-reply AMQP flows](test-request-reply-flows.md) — choose a reply matcher, set `replyTimeout`, transform replies, and attach checks.
- [How to consume queued messages, validate payloads, and run local examples](consume-and-validate-queues.md) — poll queues with `consume`, assert on payloads, and run `docker-compose.yaml` with `sbt`.
