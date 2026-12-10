# Explanation

Background discussions on how `gatling-amqp-plugin` is designed and why its AMQP interactions behave the way they do.

## Architecture and runtime design

Read these pages away from the keyboard when you want to understand the trade-offs behind the plugin's internals:

- [About the architecture](architecture.md) — system context diagram, why the Scala core and Java facade are split, why request and reply pools are separate, and how channels are pooled.
- [About message correlation and action lifecycle](message-correlation-and-lifecycle.md) — why reply routing is queue-based, trade-offs between reply matchers, why `replyTimeout` defaults to disabled, and how non-blocking `consume` polling works.
