# Gatling code style

How a simulation is written, not how to use Gatling. The Scala rules are in [`CODESTYLE.md`](CODESTYLE.md).

## Chains have names, the scenario reads as steps

```scala
// ❌
scenario("Buyer")
  .exec(http("Login").post("/login").check(jsonPath("$.token").saveAs("token")))
  .exec(http("Search").get("/items").check(jsonPath("$.items[0].id").saveAs("itemId")))

// ✅
object Shop {
  val login: ChainBuilder  = exec(http("Login").post("/login").check(jsonPath("$.token").saveAs("token")))
  val search: ChainBuilder = exec(http("Search").get("/items").check(jsonPath("$.items[0].id").saveAs("itemId")))
}

val buyer = scenario("Buyer").exec(Shop.login, Shop.search)
```

A chain with a parameter is a `def`, without one a `val`. Requests, scenarios and `setUp` are kept apart.

## One `check` for one response

```scala
// ❌
.check(jsonPath("$.items[0].id").saveAs("itemId"))
.check(jsonPath("$.items[0].price").ofType[Int].saveAs("price"))

// ✅
.check(
  jsonPath("$.items[0].id").saveAs("itemId"),
  jsonPath("$.items[0].price").ofType[Int].saveAs("price")
)
```

## Request names are constant

```scala
// ❌
http("Get item #{itemId}")

// ✅
http("Get item")
```

## A session function is a named value

```scala
// ❌
.body(StringBody(orderBody _))

// ✅
val orderBody: Expression[String] = session =>
  for {
    name <- session("username").validate[String]
    id   <- session("productId").validate[Int]
  } yield s"""{"user":"$name","product":$id}"""

.body(StringBody(orderBody))
```

One value is `map`, several are `for`.

## The DSL before own code

```scala
// ❌
.exec(session => session("itemId").validate[String].map(id => session.set("path", s"/items/$id")))
.exec(http("Get item").get("#{path}"))

// ✅
.exec(http("Get item").get("/items/#{itemId}"))
```

`doSwitch`, `doIf` and `foreach` rather than own types and a `match` over a session value.

## Shared request setup has one place

```scala
// ❌ the same header repeated on each request
http("Order").post("/order").header("X-Trace-Id", "#{randomUuid()}")

// ✅
implicit class RequestOps(private val request: HttpRequestBuilder) extends AnyVal {
  def traced: HttpRequestBuilder = request.header("X-Trace-Id", "#{randomUuid()}")
}

http("Order").post("/order").traced
```

## Java and Kotlin

The same rules. A chain is a constant in Java and a `val` in Kotlin, a session function is a lambda, and shared setup is a method in Java and an extension function in Kotlin.

```java
static final ChainBuilder LOGIN =
    exec(http("Login").post("/login").check(jsonPath("$.token").saveAs("token")));
```

```kotlin
fun HttpRequestActionBuilder.traced() = header("X-Trace-Id", "#{randomUuid()}")
```
