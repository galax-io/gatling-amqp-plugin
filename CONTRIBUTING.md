# Contributing

## Development

The build runs on sbt `2.1.4` (pinned in `project/build.properties`), which requires JDK 17 or newer. Published artifacts target Scala `2.13.18`.

```bash
# Check formatting
sbt scalafmtCheckAll scalafmtSbtCheck

# Format code
sbt scalafmtAll scalafmtSbt

# Lint (scalafix), rules in CODESTYLE.md; without --check it applies the fixes
sbt "scalafixAll --check"

# Compile
sbt clean compile

# Run unit tests (specs tagged DockerTest require Docker)
sbt test

# Start local RabbitMQ brokers from docker-compose.yaml (default user/pass guest/guest)
docker-compose up -d

# Run integration simulation (requires RabbitMQ on localhost:5672 with user/pass rabbitmq/rabbitmq)
sbt "Gatling / testOnly org.galaxio.gatling.amqp.examples.AmqpGatlingTest"

# Run the specs that need no Docker
sbt "testOnly * -- -l org.galaxio.gatling.amqp.tags.DockerTest"

# Check binary compatibility and coverage
sbt mimaReportBinaryIssues
sbt coverage test coverageReport coverageOff

# Run the shell suites
rc=0; for t in scripts/*_test.sh .githooks/*_test.sh; do bash "$t" || rc=1; done; [ "$rc" = 0 ]
```

Turn the hooks on once per clone: `brew install lefthook sbt ktlint shfmt`, then `scripts/install-hooks.sh`. The commit hook runs the jobs of `lefthook.yml`, and CI checks the same.
