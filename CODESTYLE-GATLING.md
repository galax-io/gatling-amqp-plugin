# Gatling code style

Read before writing or reviewing a simulation. The Scala rules are in [`CODESTYLE.md`](CODESTYLE.md).

Deliver a complete simulation that compiles and has passed a one-user smoke run, with the command that runs it.

## Common mistakes: check every simulation

### A failed step does not stop the user

```scala
// ❌ without a token, search and cart still run and drown the report
scenario("Buyer").exec(Shop.login, Shop.search, Shop.addToCart)

// ✅
scenario("Buyer").exitBlockOnFail(exec(Shop.login, Shop.search, Shop.addToCart))
```

### No pauses

```scala
// ❌ each user fires as fast as the system answers
exec(Shop.search).exec(Shop.addToCart)

// ✅
exec(Shop.search).pause(1.second, 2.seconds).exec(Shop.addToCart)
```

### Hardcoded token

```scala
// ❌ every user is the same user
http("Cart").get("/cart").header("Authorization", "Bearer eyJhbGciOi...")

// ✅ saved by a check of the login request
http("Cart").get("/cart").header("Authorization", "Bearer #{token}")
```

### No assertions, load fixed in code

```scala
// ❌ the run passes whatever the answers are
setUp(buyer.inject(atOnceUsers(100))).protocols(protocol)

// ✅
setUp(buyer.inject(constantUsersPerSec(rate).during(duration)))
  .protocols(protocol)
  .assertions(global.failedRequests.count.is(0L), global.responseTime.percentile(95).lt(800))
```

Pick an open or a closed load model to match the system, and do not mix them.

### A feeder that runs out

```scala
// ❌ the queue is the default: the run stops after the last record
csv("terms.csv")

// ✅ unless each record must be used once
csv("terms.csv").circular
```

### Only the status is checked

```scala
// ❌ a 2xx status is checked anyway
.check(status.is(200))

// ✅
.check(jsonPath("$.items[0].id").saveAs("itemId"))
```

Also: no DSL and no blocking calls inside a session function, and no ids in request names.

## A whole scenario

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
