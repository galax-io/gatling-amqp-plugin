# Compatibility and Dependencies Reference

Build metadata, published coordinates, runtime dependencies, and binary-compatibility baselines from `build.sbt`, `publish.sbt`, `project/build.properties`, and `project/Dependencies.scala`.

## Maven Coordinates

| Property | Value | Source |
|---|---|---|
| Group ID | `org.galaxio` | `publish.sbt` |
| Artifact ID | `gatling-amqp-plugin_2.13` | `build.sbt` |
| Latest release | `1.4.0` | GitHub Releases (`v1.4.0`) |
| License | Apache-2.0 | `publish.sbt`, `LICENSE` |
| Version scheme | `semver-spec` | `publish.sbt` |

## Platform and Tooling Matrix

| Component | Version | Source |
|---|---|---|
| Gatling | `3.13.5` (`3.13.x`) | `project/Dependencies.scala` |
| Scala | `2.13.18` (`2.13`) | `build.sbt`, `publish.sbt` |
| Java | `17+` (CI tests on Temurin `17` and `21`) | `.github/workflows/ci.yml` |
| sbt | `2.0.12` | `project/build.properties` |
| RabbitMQ (CI / `docker-compose.yaml`) | `4.1.8-management` (`4.1.8-management-alpine` in CI) | `docker-compose.yaml`, `.github/workflows/ci.yml` |
| RabbitMQ (Testcontainers unit/integration specs) | `3.13-management-alpine` | `src/test/scala/org/galaxio/gatling/amqp/integration/` |

## Library Dependencies (`project/Dependencies.scala`)

### Provided (supplied by the host Gatling project)

| Dependency | Coordinates |
|---|---|
| Gatling Core | `io.gatling % gatling-core % 3.13.5 % Provided` |
| Gatling Core Java | `io.gatling % gatling-core-java % 3.13.5 % Provided` |

### Compile (transitive runtime dependencies)

| Dependency | Coordinates |
|---|---|
| RabbitMQ Java Client | `com.rabbitmq % amqp-client % 5.37.0` |
| Apache Commons Pool2 | `org.apache.commons % commons-pool2 % 2.13.1` |
| FastUUID | `com.eatthepath % fast-uuid % 0.2.0` |

### Test and Integration

| Dependency | Coordinates | Scope |
|---|---|---|
| Gatling Highcharts | `io.gatling.highcharts % gatling-charts-highcharts % 3.13.5` | `it,test` |
| Gatling Test Framework | `io.gatling % gatling-test-framework % 3.13.5` | `it,test` |
| ScalaTest | `org.scalatest %% scalatest % 3.2.20` | `Test` |
| Testcontainers ScalaTest | `com.dimafeng %% testcontainers-scala-scalatest % 0.44.1` | `Test` |
| Testcontainers RabbitMQ | `com.dimafeng %% testcontainers-scala-rabbitmq % 0.44.1` | `Test` |

## sbt Plugins (`project/plugins.sbt`)

| Plugin | Coordinates |
|---|---|
| `sbt-ci-release` | `com.github.sbt % sbt-ci-release % 1.12.1` |
| `gatling-sbt` | `io.gatling % gatling-sbt % 4.19.2` |
| `sbt-scalafmt` | `org.scalameta % sbt-scalafmt % 2.6.2` |
| `sbt-scoverage` | `org.scoverage % sbt-scoverage % 2.4.4` |
| `sbt-mima-plugin` | `com.typesafe % sbt-mima-plugin % 1.2.1` |

## Binary Compatibility and Historical Tag Notes

- `build.sbt` checks binary compatibility via `sbt mimaReportBinaryIssues` against `mimaPreviousArtifacts := Set(organization.value %% name.value % "1.3.0")`.
- Three historical git tags (`v0.12.1`, `v0.13.0-latest`, `v1.0.5`) were never published to Maven Central and have no corresponding artifacts; use `v0.14.0`, `v0.13.0`, and `v1.0.6` respectively instead.
