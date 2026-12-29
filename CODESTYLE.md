# Code style

Functional, pragmatic Scala, and Gatling code in Scala, Java and Kotlin. Under "Scala", where an example shows two ways, the first is the one to avoid.

# Scala

Pure functions, pattern matching, types. Effects (`session`, I/O, logging) stay at the edges.

## Logic is a pure function, `session` stays outside

```scala
def cheapestInStock(products: Seq[Product]): Option[Product] =
  products.filter(_.stock > 0).sortBy(_.price).headOption
```

## Closed sets are types

```scala
def settle(status: String, failed: Boolean): String

sealed trait Auth
object Auth {
  case object Anonymous                 extends Auth
  final case class Token(value: String) extends Auth
}

def header(auth: Auth): Map[String, String] =
  auth match {
    case Auth.Anonymous    => Map.empty
    case Auth.Token(value) => Map("Authorization" -> s"Bearer $value")
  }
```

## Errors are values, exceptions stop at the edge

```scala
try Right(channel.basicGet(queue, true))
catch { case e: Throwable => Left(e) }

Try(Option(channel.basicGet(queue, true))).toEither
```

`Try` and `NonFatal` let fatal errors through. A bad input is a value too, not a `throw`:

```scala
def parsePort(raw: String): Either[String, Int] =
  raw.toIntOption.filter(port => port > 0 && port < 65536).toRight(s"bad port: $raw")
```

## One generator is `map`, several are `for`

```scala
for { id <- session("id").validate[String] } yield s"order-$id"
session("id").validate[String].map(id => s"order-$id")

for {
  id     <- session("id").validate[String]
  amount <- session("amount").validate[Int]
} yield Order(id, amount)
```

## The invalid cannot be built

```scala
final case class Delay(millis: Long)

final class Delay private (val millis: Long)
object Delay {
  def apply(millis: Long): Either[String, Delay] =
    Either.cond(millis > 0, new Delay(millis), s"delay must be positive: $millis")
}
```

## Collections instead of accumulators

```scala
val ids = results.filter(_.isRight).map(_.toOption.get)

val ids                = results.collect { case Right(id) => id }
val (errors, accepted) = results.partitionMap(identity)

def total(products: Seq[Product]): Int =
  products.foldLeft(0)((sum, product) => sum + product.price * product.stock)
```

## No `.get`, no `.head`

```scala
if (reply.isDefined) handle(reply.get) else retry()

reply match {
  case Some(message) => handle(message)
  case None          => retry()
}
```

`fold` on an `Option` only where it reads at once.

## A function is a value, not an underscore

```scala
def orderBody(session: Session): Validation[String] = ???
StringBody(orderBody _)

val orderBody: Expression[String] = session => session("id").validate[String]
StringBody(orderBody)
```

## Also

- Public methods declare their types, above all in a library.
- Effects at the edges; the logic is pure, so that it is tested without a broker or Gatling.

## Where to stop

- Where the Gatling DSL or EL is enough, write no code of your own.
- No type for a single branch.
- On a hot path a `var` or `while` is fine inside a function that stays pure from outside.

# Gatling

## A scenario

A failed step stops the user, data is correlated with `check` and `#{}`, there are pauses, the load and the URL come from outside, and request names carry no ids.

```scala
val search: ChainBuilder =
  feed(terms).exec(
    http("Search").get("/items").queryParam("q", "#{term}")
      .header("Authorization", "Bearer #{token}")
      .check(
        jsonPath("$.items[0].id").saveAs("itemId"),
        jsonPath("$.items[0].price").ofType[Int].saveAs("price")
      )
  )

private def chooseQuantity(budget: Int): ChainBuilder =
  exec { session =>
    session("price").validate[Int].map(price => session.set("quantity", (budget / price).max(1)))
  }

private val buyer = scenario("Buyer").exitBlockOnFail(
  exec(Shop.login)
    .pause(1.second, 2.seconds)
    .exec(Shop.search)
    .pause(1.second, 2.seconds)
    .exec(Shop.addToCart)
)

setUp(
  buyer.inject(
    rampUsersPerSec(0).to(rate).during(duration / 4),
    constantUsersPerSec(rate).during(duration)
  )
).protocols(http.baseUrl(baseUrl))
  .assertions(
    global.failedRequests.count.is(0L),
    global.responseTime.percentile(95).lt(800)
  )
```

Java:

```java
private static ChainBuilder chooseQuantity(int budget) {
  return exec(session -> session.set("quantity", Math.max(budget / session.getInt("price"), 1)));
}

static final ChainBuilder ADD_TO_CART =
    chooseQuantity(100).exec(
        http("Add to cart")
            .post("/cart")
            .header("Authorization", "Bearer #{token}")
            .body(StringBody("{\"itemId\":\"#{itemId}\",\"quantity\":#{quantity}}")).asJson()
            .check(status().is(201)));

private final ScenarioBuilder buyer =
    scenario("Buyer")
        .exitBlockOnFail()
        .on(
            exec(Shop.LOGIN)
                .pause(Duration.ofSeconds(1), Duration.ofSeconds(2))
                .exec(Shop.SEARCH)
                .pause(Duration.ofSeconds(1), Duration.ofSeconds(2))
                .exec(Shop.ADD_TO_CART));
```

Kotlin:

```kotlin
private fun chooseQuantity(budget: Int) = exec { session ->
    session.set("quantity", (budget / session.getInt("price")).coerceAtLeast(1))
}

val addToCart = chooseQuantity(budget = 100).exec(
    http("Add to cart")
        .post("/cart")
        .header("Authorization", "Bearer #{token}")
        .body(StringBody("""{"itemId":"#{itemId}","quantity":#{quantity}}""")).asJson()
        .check(status().shouldBe(201))
)

init {
    setUp(
        buyer.injectOpen(
            rampUsersPerSec(0.0).to(rate).during(duration.dividedBy(4)),
            constantUsersPerSec(rate).during(duration)
        )
    ).protocols(http.baseUrl(baseUrl))
        .assertions(
            global().failedRequests().count().shouldBe(0L),
            global().responseTime().percentile(95.0).lt(800)
        )
}
```

- Pick an open or a closed load model to match the system, and do not mix them.
- Check the response body; a 2xx status is checked anyway.
- No DSL and no blocking calls inside a session function.

## Own code inside the DSL

| Need | Scala | Java and Kotlin |
|---|---|---|
| body or parameter from code | `Session => Validation[T]` | a function `Session -> T` |
| types in a feeder | `transform { case ("age", v: String) => v.toInt }` | `transform((key, value) -> …)` |
| own feeder | `Iterator[Map[String, T]]` | `Iterator<Map<String, Object>>` |
| process a check result | `findAll.transform(_.sum)` | `findAll().transform(…)` |
| own validation | gets `Option[T]`, returns `Validation[Option[T]]` | gets `T`, throws on failure |
| reuse request setup | `implicit class` on `HttpRequestBuilder` | a method or an extension function |
| branches and loops | `doIfOrElse`, `foreach`, `asLongAs`, `tryMax` | the same, blocks with `.then()` and `.on()` |
| values without code | `#{inStock(0)}`, `#{inStock.size()}`, `#{randomUuid()}` | the same |

```scala
implicit class RequestOps(private val request: HttpRequestBuilder) extends AnyVal {
  def traced: HttpRequestBuilder = request.header("X-Trace-Id", "#{randomUuid()}")
}

private val orderBody: Expression[String] = session =>
  for {
    name <- session("username").validate[String]
    ref  <- session("orderRef").validate[String]
    id   <- session("productId").validate[Int]
  } yield s"""{"user":"$name","ref":"$ref","product":$id}"""

val order: ChainBuilder =
  exec(http("Order").post("/order").body(StringBody(orderBody)).asJson.check(status.is(201)))

val checkout: ChainBuilder =
  foreach("#{inStock}", "productId") {
    feed(orderRefs)
      .exec(_.remove("status"))
      .exec(tryMax(3)(order))
      .exec(waitDone)
  }
```

`remove("status")` keeps the status of the last order from ending the polling of the next one.

## Branching on a response value

`doSwitch` is enough; no own types and no `match`. An unknown value is skipped silently, `doSwitchOrElse` catches it. In Java and Kotlin: `doSwitch("#{state}").on(onCase("PAID").then(…), …)`.

```scala
doSwitch("#{state}")(
  "PAID"     -> exec(http("Receipt").get("/receipt")),
  "REJECTED" -> exec(http("Retry").get("/retry")),
  "NEW"      -> exec(http("Wait").get("/wait"))
)
```

## Traps

All of these compile and do not fail the run.

| Written | What happens |
|---|---|
| `session.set(...)`, the old `session` returned | the value is lost |
| `http(...)` inside `exec { session => … }` | the request is not sent |
| Scala: `_ => Success("#{x}")` | the server gets `#{x}` as text |
| `queryParam("t", System.nanoTime().toString)` | one value for all users; a function of `Session` gives each its own |
| Scala: `session("nope").as[String]` | the step fails, the user goes on; `validate[String]` returns a `Failure` |
| Java: `session.getString("nope")` | returns `null`; `getInt` fails the step |
| Scala: `asOption[String]` on a JSON `null` | `ClassCastException`, with 0 KO in the report; use `session.attributes.get("x").collect { case s: String => s }` |

Stop a user after a failed step with `exitHereIfFailed` or `exitBlockOnFail`.

# Enforcement

Scalafix (`.scalafix.conf`) enforces the bans and runs in CI; `sbt scalafixAll scalafmtAll` applies its fixes. A suppression is `// scalafix:ok <Rule>` on the line, where a Java or Gatling signature leaves no other way, or where a `var` is the plainest form, as state private to an actor.
