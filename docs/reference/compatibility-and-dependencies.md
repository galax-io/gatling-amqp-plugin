# Compatibility and Dependencies Reference

Build metadata, published coordinates, runtime dependencies, and binary-compatibility notes from `build.sbt`, `publish.sbt`, `project/build.properties`, and `project/Dependencies.scala`.

## Maven Coordinates

| Property | Value | Source |
|---|---|---|
| Group ID | `org.galaxio` | `publish.sbt` |
| Artifact ID | `gatling-amqp-plugin_2.13` | `build.sbt` |
| Latest release | `1.4.0` | GitHub Releases (`v1.4.0`) |
| License | Apache-2.0 | `publish.sbt`, `LICENSE` |
| Version scheme | `semver-spec` | `publish.sbt` |

## Platform and Tooling Matrix

| Component | Release `1.4.0` | `main` (next release `1.5.0`) | Source |
|---|---|---|---|
| Gatling | `3.13.5` (`3.13.x`) | `3.13.5` (`3.13.x`) | `project/Dependencies.scala` |
| Scala | `2.13.18` (`2.13`) | `2.13.18` (`2.13`) | `build.sbt`, `publish.sbt` |
| Java | `17+` | `17+` | Runtime requirement |
| sbt | `2.0.12` | `2.1.4` | `project/build.properties` |
| RabbitMQ | `4.1.8-management` | `4.1.8-management` | `docker-compose.yaml` |

## Library Dependencies (`project/Dependencies.scala`)

### Provided (supplied by the host Gatling project)

| Dependency | Coordinates |
|---|---|
| Gatling Core | `io.gatling % gatling-core % 3.13.5 % Provided` |
| Gatling Core Java | `io.gatling % gatling-core-java % 3.13.5 % Provided` |

### Compile (transitive runtime dependencies)

| Dependency | Release `1.4.0` | `main` (next release `1.5.0`) |
|---|---|---|
| RabbitMQ Java Client | `com.rabbitmq % amqp-client % 5.37.0` | `com.rabbitmq % amqp-client % 5.39.0` (excludes `io.netty`) |
| Apache Commons Pool2 | `org.apache.commons % commons-pool2 % 2.13.1` | `org.apache.commons % commons-pool2 % 2.13.1` |
| FastUUID | `com.eatthepath % fast-uuid % 0.2.0` | `com.eatthepath % fast-uuid % 0.2.0` |

Since `1.5.0`, the next release, the plugin does not bring Netty: the simulation keeps the version of Gatling. Releases `1.3.1` to `1.4.0` bring Netty `4.2.18`, and with Gatling `3.13.5` every HTTPS request of the simulation then ends with `NoSuchMethodError: SSL.getGroupName`; use `1.3.0` or exclude `io.netty` from the plugin.

The RabbitMQ client has a Netty transport of its own, which is off by default and needs Netty `4.2`. A `ConnectionFactory` that turns it on with `netty()` does not work with the Netty `4.1` of Gatling `3.13`.

## Deprecated API

These contracts are deprecated since `1.5.0`, the next release. The `1.4.0` artifact does not carry the annotations. They still work and their behavior is unchanged.

| Deprecated (Scala and Java/Kotlin) | What to use now |
|---|---|
| `rabbitmq`, `rabbitReceiver` (Scala only), `RabbitMQConnectionFactoryBuilder`, `RabbitMQConnectionFactoryBuilderBase`, the implicit `rabbitMQ2ConnectionFactory` (Scala only) | Create a `com.rabbitmq.client.ConnectionFactory` and pass it to `connectionFactory(...)`. See [How to connect to RabbitMQ](../how-to/connect-to-rabbitmq.md). |
| `useSslProtocol()`, `useSslProtocol(protocol)` on the builder | Configure TLS on your own `ConnectionFactory`, as in [Connect with TLS](../how-to/connect-to-rabbitmq.md#connect-with-tls-without-the-builder). Both ways reject an untrusted certificate and a wrong host name. |
| `replyTimeout(...)` on the protocol | No replacement in `1.x`. Keep using it: without it, unanswered requests never time out. |
| `usePublisherConfirms` | No replacement in `1.x`. Keep using it when a publish must wait for the broker confirm. |

## Binary Compatibility and Historical Tag Notes

- `1.4.0` maintains binary compatibility with `1.3.0` under the `semver-spec` versioning scheme (`publish.sbt`). On `main` (next release `1.5.0`), binary compatibility is checked against `1.4.0` (`mimaPreviousArtifacts` in `build.sbt`).
- Three historical git tags (`v0.12.1`, `v0.13.0-latest`, `v1.0.5`) were never published to Maven Central and have no corresponding artifacts; use `v0.14.0`, `v0.13.0`, and `v1.0.6` respectively instead.
