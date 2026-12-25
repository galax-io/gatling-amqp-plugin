# gatling-amqp-plugin Constitution

## Scope

`gatling-amqp-plugin` is a published library: the AMQP/RabbitMQ protocol for
Gatling (publish, request-reply and consume), released to Maven Central as
`org.galaxio:gatling-amqp-plugin_2.13`. Its users are load-test projects outside
this repository, so every principle below protects what they compile and run
against.

## Core Principles

### I. Binary Compatibility Is Gated

- A change MUST pass `sbt mimaReportBinaryIssues` against the previous
  artifact named in `mimaPreviousArtifacts` (`build.sbt`, currently `1.4.0`);
  this is a blocking step of `.github/workflows/ci.yml`.
- A change MUST NOT add MiMa filters or lower `mimaPreviousArtifacts` to make a
  break pass. A deliberate break MUST be approved by the maintainer and ship in a
  new MAJOR version (`versionScheme := Some("semver-spec")` in `publish.sbt`).
- After a release, `mimaPreviousArtifacts` MUST move to that released version,
  never to an unpublished tag.

Rationale: users upgrade the plugin inside existing simulations; MiMa is the
only mechanical proof that their compiled code still links.

### II. Scala DSL and Java API Are One Contract

- The public surface is the Scala DSL (`org.galaxio.gatling.amqp.Predef`,
  `AmqpDsl`, and the `protocol`, `request`, `checks` builders) and the Java facade
  (`src/main/java/org/galaxio/gatling/amqp/javaapi/`), which Kotlin users also
  call. Changing a public signature, builder method, or DSL behavior in either
  MUST be approved by the maintainer (`AGENTS.md`, "Ask first").
- The Java facade MUST stay a thin delegation to the Scala implementation (as
  `javaapi/AmqpDsl.java` does); it MUST NOT reimplement protocol logic.
- A new user-facing DSL capability MUST be reachable from both the Scala DSL and
  the Java facade in the same change, or the spec MUST state why one is left out.

Rationale: Java and Kotlin users get the plugin only through the facade; logic
in two places drifts.

### III. Defaults and Semantics Are Observable Behavior

- The defaults documented in `README.md` (non-persistent delivery mode, matching
  replies by `messageId`, the channel pool size, the consume timeout, the reply
  timeout) MUST NOT change without the maintainer's approval and a README update
  in the same change.
- Reply routing stays queue-based, and the request destinations stay
  `queueExchange`, `directExchange` and `topicExchange`, unless a spec approved by
  the maintainer changes them.

Rationale: a changed default silently alters the load a test produces and the
results it reports, without any compile error.

### IV. Every Broker Outcome Reaches Gatling

- A publish failure, a failed check, a reply timeout or a consume timeout MUST
  end the request as a KO in Gatling statistics (unless the user marked the
  request `.silent`); it MUST NOT be swallowed or only logged.
- Changes in `client/` (connection pool, channel factory, message tracker,
  publisher) and `action/` MUST preserve connection and channel lifecycle:
  channels returned to the pool are usable, closed channels are invalidated, and
  pools, tracker channels and connections are closed on Gatling termination
  (`registerOnTermination` in `AmqpProtocol.scala`).

Rationale: AMQP interactions are stateful; a lost error or a leaked channel
shows up only under load, as wrong numbers in a report.

### V. Real Broker over Mocks, Tests First (NON-NEGOTIABLE)

Every behavior change is driven by a test that failed first, and runtime
behavior MUST be proven against a real RabbitMQ wherever a real path exists.

- Every behavior change is driven by a test that failed first, run via the verified commands in
  `.specify/memory/tdd-profile.md`: a test exists and has been observed failing, for the right
  reason, before the code that makes it pass; failure output is recorded in
  `specs/<feature>/tdd/cycle-log.md`.
- Test tasks are not optional: `tasks.md` places each behavior's test task before its
  implementation task, and the implementation task is not started until the test is red.
- Tests are never weakened, skipped, deleted, or filtered out to reach green. When a test
  and the code disagree, `spec.md` decides which is wrong.
- Every acceptance criterion in `spec.md` has at least one acceptance test that exercises the
  real entry point.
- Refactoring happens only on a green suite while keeping behavior tests intact.
- Test strength is verified, not assumed: mutation testing on the changed files where a
  mutation tool exists, and a deliberate-mutant spot check where it does not.
- Runtime behavior MUST be proven against a real RabbitMQ: Testcontainers specs
  tagged `DockerTest` (`src/test/scala/org/galaxio/gatling/amqp/integration/`) or
  the Gatling example run `AmqpGatlingTest` against the CI broker service.
- RabbitMQ client or Gatling internals MUST NOT be mocked where such a real
  path exists (`AGENTS.md`, "Never").
- A refactoring never changes a test in the same commit as a behavior change.

Rationale: the plugin's value is correct behavior against a real broker; mocks
of the AMQP client hide exactly the failures users hit.

### VI. Gatling Is the Host, Its Version Is Deliberate

- `gatling-core` and `gatling-core-java` MUST stay `Provided`
  (`project/Dependencies.scala`): the user's Gatling supplies them.
- The Gatling version (`gatlingVersion`) and the Scala 2 to Scala 3 move MUST
  change only as a deliberate, maintainer-approved upgrade; the ignore rules in
  `.scala-steward.conf` that keep bots off them MUST NOT be removed otherwise.
- A new runtime dependency or a dependency upgrade MUST be approved by the
  maintainer (`AGENTS.md`, "Ask first"); every runtime dependency becomes a
  transitive dependency of every user.

Rationale: the plugin runs inside the user's Gatling; a version clash breaks
their test at startup.

### VII. Releases Are Immutable and Human-Triggered

- A release MUST be a `vX.Y.Z` tag pushed by a human on `main` or a `release/*`
  branch; `.github/workflows/release.yml` refuses other tags. Merging to `main`
  MUST NOT publish anything.
- A published version MUST NOT be republished or retagged. The tags `v0.12.1`,
  `v0.13.0-latest` and `v1.0.5` have no artifact and MUST NOT be republished or
  treated as installable (`AGENTS.md`, "Release").
- The Gatling and GatlingIt configuration artifacts MUST stay unpublished
  (`publishArtifact := false` in `build.sbt`).
- Signing and Sonatype credentials (`PGP_SECRET`, `PGP_PASSPHRASE`,
  `SONATYPE_USERNAME`, `SONATYPE_PASSWORD`) live only as GitHub secrets used by
  `release.yml`; they MUST NOT be committed or used by other workflows.
- Workflows keep least privilege (`permissions: contents: read` unless a job
  needs more).

Rationale: Maven Central is immutable; a wrong release cannot be taken back.

### VIII. The Build Is Reproducible from Its Files

- `build.sbt`, `publish.sbt`, `project/Dependencies.scala`, `project/plugins.sbt`
  and `project/build.properties` are the source of truth for the build; versions
  MUST NOT be overridden elsewhere.
- CI MUST NOT restore the sbt 2 task cache or `target/` (the `disk-cache: false`
  and "Discard sbt 2 task cache" steps), so no test is skipped incrementally.
- Published for Scala 2.13 (`scalaVersion` in `build.sbt`); runs on Java 17 or
  newer, and CI tests on Java 17 and 21.
- Builds on sbt 2 at the exact version pinned in `project/build.properties`,
  with `--server` in `.sbtopts`.
- Formatting is `scalafmt` with `.scalafmt.conf`; CI fails on unformatted code.

Rationale: sbt 2 caches task results; a restored cache can report green tests
that never ran.

### IX. Documentation-Only Comments

- **Documentation-only comments:** Code comments MUST be used strictly for documentation
  attached to packages or declarations (public API docs, docstrings, generated or contract
  documentation) and mandatory tool directives (`// Deprecated:`, `//nolint:` with reason,
  `//go:`, `# shellcheck disable=`, action SHA version pins, or compiler-warning suppressions).
  Explanatory comments inside function, method, or test bodies — whether explaining what or
  why, or excusing hacks, workarounds, or unclear code — are FORBIDDEN: fix the underlying
  code or design so it is self-explanatory. Where code you change holds such a comment, remove
  it and rework the code it excuses.

Rationale: a comment that excuses unclear code leaves the defect in place and
teaches the next reader to live with it.

## Governance

- This constitution supersedes every other practice document in the repository; `AGENTS.md`
  MUST agree with it, and where the two conflict this document wins.
- It is changed by a pull request that the maintainer merges.
- Versioning: MAJOR — a principle is removed or redefined incompatibly; MINOR — a principle is
  added or materially expanded; PATCH — wording with no change of meaning.
- A plan's Constitution Check names only the principles the change touches.
- An exception to a principle MUST name an owner and a removal date, and is
  recorded in the plan's Complexity Tracking.

**Version**: 2.1.0 | **Ratified**: 2026-10-20 | **Last Amended**: 2026-12-25
