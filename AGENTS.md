# gatling-amqp-plugin — Agent Guide

AMQP/RabbitMQ protocol plugin for Gatling: publish, request-reply and consume. A published library, `org.galaxio:gatling-amqp-plugin_2.13`: its public Scala and Java APIs are compatibility-sensitive.

## Role

Principal Engineer: Scala, Java and Kotlin, Gatling plugin design, AMQP/RabbitMQ, load testing. The principles of this repository are in `.specify/memory/constitution.md`.

## Stack

Scala 2.13.18 on sbt 2.0.12, Java 17+ (CI: Temurin 17 and 21), Gatling 3.13.5 (`Provided`). RabbitMQ Java client, commons-pool2, fast-uuid; a Java API facade usable from Kotlin; ScalaTest, Testcontainers RabbitMQ, scoverage, MiMa.

## Commands

```bash
# hooks         scripts/install-hooks.sh once per clone (brew install lefthook sbt ktlint shfmt); the hook runs lefthook.yml, CI checks the same
# install       sbt update Test/compile scalafmtCheckAll scalafmtSbtCheck mimaReportBinaryIssues coverage update coverageOff
# test          sbt test
# release-check sbt clean compile test
# release-check sbt mimaReportBinaryIssues
# release-check sbt coverage test coverageReport coverageOff
# release-check sbt "Gatling / testOnly org.galaxio.gatling.amqp.examples.AmqpGatlingTest"
```

A change is done when the tests above pass and the jobs of `lefthook.yml`, the formatters and linters, find nothing; run them by hand where the hook does not run. The `# release-check` lines are what the release checks besides: run one when the change touches what it checks.

## Structure

`src/main/scala/org/galaxio/gatling/amqp/` -> the Scala DSL and runtime: `protocol/` protocol and components, `request/` message model and request builders, `action/` publish, request-reply and consume, `checks/` check materialization, `client/` connection pool, channel factory, publisher and message tracker; `src/main/java/org/galaxio/gatling/amqp/javaapi/` -> the Java/Kotlin facade; `src/test/scala/` -> specs and Scala examples; `src/test/{java,kotlin}/` -> facade examples; `docs/` -> user documentation; `docker-compose.yaml` -> two local RabbitMQ brokers.

## Architecture

Keep the architecture simple: protocol config builds shared AMQP components, actions call the client layer, checks map broker responses back into Gatling sessions. A class takes a narrow interface and gets its dependencies injected; it does not construct its own internals or merge concerns.

AMQP interactions are stateful: review connection lifecycle, channel reuse, acknowledgements, publisher confirms and error propagation carefully. Changes in `client/`, channel tracking or action execution can affect both correctness and observability under load. Treat the Scala DSL, Java builders, defaults and plugin semantics as compatibility-sensitive.

## Test Model

The test strategy is the constitution's Principle V; this is how each layer runs.

| Layer | What it covers | Run |
|---|---|---|
| unit | protocol, request and client behaviour without a broker | `sbt "testOnly * -- -l org.galaxio.gatling.amqp.tags.DockerTest"` |
| integration | real RabbitMQ through Testcontainers, specs in `integration/` tagged `DockerTest`; needs Docker | `sbt test` (unit and integration) |
| Gatling example | `AmqpGatlingTest` against RabbitMQ on `localhost:5672` with user and password `rabbitmq` (CI's service; the brokers of `docker-compose.yaml` use `guest`) | `sbt "Gatling / testOnly org.galaxio.gatling.amqp.examples.AmqpGatlingTest"` |
| binary compatibility | MiMa against `mimaPreviousArtifacts` in `build.sbt` | `sbt mimaReportBinaryIssues` |
| shell | hermetic bash suites of the scripts and git hooks | `bash <suite>` for each `scripts/*_test.sh` and `.githooks/*_test.sh` |

On sbt 2 `sbt test` is incremental (`testQuick`): it runs what its cache does not already hold as passed, so a success can mean that no test ran. CI restores no sbt task cache.

## Boundaries

**Always:** preserve backward compat for published public APIs and any downstream consumers. `build.sbt` + `project/` = dependency truth, `.github/workflows/` = CI/release truth. Prefer small, clear, backward-compatible changes unless the task requires otherwise. Prefer integration tests against a real RabbitMQ for runtime validation.

**Ask first**, when the task or its spec does not already say so: a new or upgraded dependency, a breaking change of a published API or a serialized format, a change of how a release is built or published, a licence change; here also a change of a public Scala or Java signature, of DSL behaviour or of a default. Others depend on these, and a published version cannot be taken back. With no one to answer, leave that part undone and say so in the answer.

**Never:** mock the RabbitMQ client or Gatling internals where a real integration path exists; write explanatory comments inside function, method, or test bodies (comments are strictly for package/declaration documentation and mandatory tool directives); when changing code that holds such a comment, remove it and rework the code it excuses.

## Release

The maintainer releases from `galax-io/galaxio-sdlc-backlog` with `scripts/release.sh gatling-amqp-plugin [vX.Y.Z]`; a patch is tagged on `release/X.Y.0` after a cherry-pick. This repository has no `release-build.yml`, so `scripts/release-build.sh`, the release of a business milestone, does not release it.

What a release publishes: the library on Maven Central and a GitHub Release, by `release.yml` on the tag `vX.Y.Z`, which runs `sbt clean compile test` first; its notes come from git-cliff (`cliff.toml`). Merging to `main` publishes nothing.

- The version comes from the tag (dynver).
- Tags only on `main` or `release/*`: `release.yml` rejects any other.
- The tag is pushed under a person's account: GitHub starts no workflow for a ref pushed with `GITHUB_TOKEN`.
- Never delete a release tag once publishing has started (the registry deployment sticks), and never reuse a version number (Sonatype Central rejects it for good).
- `v0.12.1`, `v0.13.0-latest` and `v1.0.5` have no artifact on Maven Central, from an earlier release mechanism (#76); `v0.14.0`, `v0.13.0` and `v1.0.6` supersede them. Do not treat them as installable and do not republish them: a publish from an old commit risks an artifact built against stale dependency resolutions.
