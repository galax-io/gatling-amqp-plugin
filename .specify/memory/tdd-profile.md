---
detected_at: 842bdf0
ecosystems: [scala, shell]
default: scala
stacks:
  scala:
    cwd: .
    runner: scalatest
    single: null
    file: null
    suite: "sbt -batch test"
    watch: null
    coverage: "sbt -batch coverage test coverageReport coverageOff"
    mutation: null
    acceptance: null
    property: null
    approval: null
    contract: null
    test_glob: "src/test/scala/**/*Spec.scala"
    exemplar:
      unit: src/test/scala/org/galaxio/gatling/amqp/protocol/MessageMatcherSpec.scala
      acceptance: src/test/scala/org/galaxio/gatling/amqp/integration/AmqpPluginIntegrationSpec.scala
    helpers:
      - src/test/scala/org/galaxio/gatling/amqp/tags/DockerTest.scala
      - src/test/scala/io/gatling/amqp/testkit/CapturingStatsEngine.scala
      - src/test/scala/io/gatling/core/stats/NoOpStatsEngine.scala
  shell:
    cwd: .
    runner: bash
    single: null
    file: "bash {file}"
    suite: "bash scripts/check-speckit_test.sh && bash .githooks/post-checkout_test.sh"
    watch: null
    coverage: null
    mutation: null
    acceptance: null
    property: null
    approval: null
    contract: null
    test_glob: "{scripts,.githooks}/*_test.sh"
    exemplar:
      unit: scripts/check-speckit_test.sh
    helpers: []
verified: [file, suite, coverage]
suite_baseline: green
suite_seconds: 59
---

# TDD Stack Profile

## Conventions to match

### Scala (`scala`)

- Test suites live under `src/test/scala/org/galaxio/gatling/amqp/` and end in `*Spec.scala` (`AnyFlatSpec` or `AnyWordSpec` with `org.scalatest.matchers.should.Matchers`).
- Unit specs run without Docker (for example `src/test/scala/org/galaxio/gatling/amqp/protocol/MessageMatcherSpec.scala`).
- Broker integration specs live under `src/test/scala/org/galaxio/gatling/amqp/integration/` (for example `src/test/scala/org/galaxio/gatling/amqp/integration/AmqpPluginIntegrationSpec.scala`), extend `ForAllTestContainer` with `RabbitMQContainer`, and tag cases `taggedAs DockerTest` (`src/test/scala/org/galaxio/gatling/amqp/tags/DockerTest.scala`).
- Reuse `src/test/scala/io/gatling/amqp/testkit/CapturingStatsEngine.scala` and `src/test/scala/io/gatling/core/stats/NoOpStatsEngine.scala` for `StatsEngine` doubles rather than writing new stubs.
- Format Scala and sbt sources with `sbt scalafmtAll scalafmtSbt` before committing; CI enforces `sbt scalafmtCheckAll scalafmtSbtCheck`.

### Shell (`shell`)

- Shell tests live alongside their scripts as `scripts/check-speckit_test.sh` and `.githooks/post-checkout_test.sh`.
- Each script creates a temporary directory (`mktemp -d`) cleaned via `trap` and runs hermetic assertions with `pass`/`fail` counters.

## Notes and constraints

- `single: null` for Scala: `sbt -batch 'testOnly org.galaxio.gatling.amqp.protocol.MessageMatcherSpec -- -z "nonexistent_xyz_123"'` exits `0` with `Total number of tests run: 0` (`No tests were executed`), and sbt splits unquoted multi-word `-z` patterns.
- `file: null` for Scala: `sbt -batch "testOnly ..."` expects a Scala suite class name or wildcard (`sbt -batch "testOnly *MessageMatcherSpec"`), not a filesystem `{file}` path (`No tests match the patterns`). Run a whole suite by class name instead.
- Fast inner-loop unit subset (excludes `DockerTest` Testcontainers specs): `sbt -batch "testOnly * -- -l org.galaxio.gatling.amqp.tags.DockerTest"` ran 113 unit tests across 12 suites in ~1 s (observed).
- `sbt -batch test` runs 142 tests across 12 suites (113 unit + 29 `DockerTest` Testcontainers RabbitMQ tests) in ~45 s sbt time (~59 s wall clock); requires a running Docker daemon.
- `sbt -batch coverage test coverageReport coverageOff` uses `sbt-scoverage` 2.4.4 (`project/plugins.sbt`) and generates `scoverage.xml`, `cobertura.xml`, and HTML reports (observed: stmt `44.01%`, branch `36.07%`).
- `acceptance: null`: CI runs `sbt "Gatling / testOnly org.galaxio.gatling.amqp.examples.AmqpGatlingTest"` against a RabbitMQ service on `localhost:5672` (`docker-compose.yaml`); not run standalone without bringing up the Compose broker.
- `mutation: null`: no mutation-testing plugin is configured in `project/plugins.sbt` (ecosystem default: PIT / sbt-stryker); use deliberate-mutant spot checks during verification.
- `property: null`: `AmqpPublisherFailureSpec` uses ScalaTest `TableDrivenPropertyChecks` for table cases; no generative property-based library (such as ScalaCheck) is configured.
- `watch: null`, `approval: null`, `contract: null` (not configured/verified).
- CI notes (`ci.yml`): sbt 2 caches task results in `~/.cache/sbt`; run `sbt -batch clean test` when an uncached run is required.
- Shell scripts (`shell`) have no per-test filter (`single: null`); run each test script with `bash {file}`.
