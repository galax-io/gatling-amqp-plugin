# Code style

Write functional, pragmatic Scala:

- A `sealed trait` instead of strings and boolean flags, so the compiler warns about a forgotten case.
- Errors are values, `Either[DomainError, A]`. Catch exceptions at the edge, with `Try(...).toEither` or `NonFatal`, not `Throwable`.
- Do not construct the invalid: check in a smart constructor, so that the type guarantees it from there on.
- `collect`, `foldLeft` and `partitionMap` instead of `filter`, `map` and an accumulator.
- No `.get` or `.head`: `getOrElse`, `headOption` or pattern matching.
- `fold` on an `Option` only where it reads at once, otherwise `match`.
- Public methods declare their types, above all in a library.
- Effects at the edges; the logic is pure, so that it is tested without a broker or Gatling.

Scalafix (`.scalafix.conf`) enforces the bans and runs in CI; `sbt scalafixAll scalafmtAll` applies its fixes. A suppression is `// scalafix:ok <Rule>` on the line, where a Java or Gatling signature leaves no other way, or where a `var` is the plainest form, as state private to an actor.
