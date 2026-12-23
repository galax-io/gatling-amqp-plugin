# Java & Kotlin API Reference

Entry points and builders in `org.galaxio.gatling.amqp.javaapi` for Java and Kotlin simulations. The Java facade delegates to the Scala implementation (`org.galaxio.gatling.amqp`).

## Imports

### Java

```java
import static io.gatling.javaapi.core.CoreDsl.*;
import static org.galaxio.gatling.amqp.javaapi.AmqpDsl.*;
import org.galaxio.gatling.amqp.javaapi.protocol.*;
```

### Kotlin

```kotlin
import io.gatling.javaapi.core.CoreDsl.*
import org.galaxio.gatling.amqp.javaapi.AmqpDsl.*
import org.galaxio.gatling.amqp.javaapi.protocol.*
```

## `org.galaxio.gatling.amqp.javaapi.AmqpDsl`

| Method | Signature | Returns | Notes |
|---|---|---|---|
| `amqp()` | `public static AmqpProtocolBuilderBase amqp()` | `AmqpProtocolBuilderBase` | Starts protocol configuration. |
| `amqp(requestName)` | `public static AmqpDslBuilderBase amqp(String requestName)` | `AmqpDslBuilderBase` | Accepts Gatling EL strings (e.g. `"req-#{id}"`). |
| `rabbitmq()` | `public static RabbitMQConnectionFactoryBuilderBase rabbitmq()` | `RabbitMQConnectionFactoryBuilderBase` | Starts RabbitMQ connection factory builder. Deprecated after `1.4.0`. |
| `simpleCheck` | `public static AmqpChecks.AmqpCheckTypeWrapper simpleCheck(Function1<AmqpProtocolMessage, Boolean> f)` | `AmqpChecks.AmqpCheckTypeWrapper` | Custom predicate check on `AmqpProtocolMessage`. |
| `responseCode` | `public static ExtendedCheckBuilder responseCode()` | `ExtendedCheckBuilder` | Builds a response-code check (`notIn(...)`). |

Unlike the Scala DSL, `javaapi.AmqpDsl` does not expose `rabbitReceiver`, `queue(...)`, or `exchange(...)` helper methods. Construct `AmqpQueue` and `AmqpExchange` directly with `new`.

## `javaapi.protocol`

`connectionFactory(...)` accepts any `com.rabbitmq.client.ConnectionFactory`. The connection factory builder, including both `useSslProtocol` methods, is deprecated after `1.4.0`; so are `replyTimeout` and `usePublisherConfirms`. See [Deprecated API](compatibility-and-dependencies.md#deprecated-api).

### `RabbitMQConnectionFactoryBuilderBase`

- **Signature:** `public RabbitMQConnectionFactoryBuilder host(String host)`
- **Parameters:** `host` — broker hostname or IP.
- **Returns:** `RabbitMQConnectionFactoryBuilder` (there is no `default()` method in `javaapi`).

### `RabbitMQConnectionFactoryBuilder`

| Method | Signature | Default |
|---|---|---|
| `username` | `public RabbitMQConnectionFactoryBuilder username(String rabbitUsername)` | `None` |
| `password` | `public RabbitMQConnectionFactoryBuilder password(String rabbitPassword)` | `None` |
| `port` | `public RabbitMQConnectionFactoryBuilder port(Integer port)` | `None` |
| `vhost` | `public RabbitMQConnectionFactoryBuilder vhost(String rabbitVHost)` | `None` |
| `automaticRecovery` | `public RabbitMQConnectionFactoryBuilder automaticRecovery(Boolean enabled)` | `true` |
| `networkRecoveryInterval` | `public RabbitMQConnectionFactoryBuilder networkRecoveryInterval(Long millis)` | `None` |
| `topologyRecovery` | `public RabbitMQConnectionFactoryBuilder topologyRecovery(Boolean enabled)` | `true` |
| `connectionTimeout` | `public RabbitMQConnectionFactoryBuilder connectionTimeout(Integer millis)` | `None` |
| `requestedHeartbeat` | `public RabbitMQConnectionFactoryBuilder requestedHeartbeat(Integer seconds)` | `None` |
| `requestedChannelMax` | `public RabbitMQConnectionFactoryBuilder requestedChannelMax(Integer max)` | `None` |
| `useSslProtocol()` | `public RabbitMQConnectionFactoryBuilder useSslProtocol()` | `false` |
| `useSslProtocol(protocol)` | `public RabbitMQConnectionFactoryBuilder useSslProtocol(String protocol)` | `None` |
| `build` | `public ConnectionFactory build()` | — |

Call `.build()` explicitly when passing the result to `amqp().connectionFactory(...)`.

### `AmqpQueue`

- **Constructor:** `public AmqpQueue(String name, boolean durable, boolean exclusive, boolean autoDelete, Map<String, Object> arguments)`
- **Getters:** `getName()`, `getDurable()`, `getExclusive()`, `getAutoDelete()`, `getArguments()`.
- **Note:** All five constructor parameters are required (no default values in Java).

### `AmqpExchange`

- **Constructor:** `public AmqpExchange(String name, BuiltinExchangeType exchangeType, boolean durable, boolean autoDelete, Map<String, Object> arguments)`
- **Getters:** `getName()`, `getExchangeType()`, `getDurable()`, `getAutoDelete()`, `getArguments()`.
- **Note:** All five constructor parameters are required.

### `AmqpProtocolBuilderBase`

- `public AmqpProtocolBuilder connectionFactory(ConnectionFactory cf)`
- `public AmqpProtocolBuilder connectionFactory(ConnectionFactory requestConnectionFactory, ConnectionFactory replyConnectionFactory)`

### `AmqpProtocolBuilder`

Implements `io.gatling.javaapi.core.ProtocolBuilder`.

| Method | Signature | Notes |
|---|---|---|
| `usePersistentDeliveryMode` | `public AmqpProtocolBuilder usePersistentDeliveryMode()` | Delivery mode `2`. |
| `useNonPersistentDeliveryMode` | `public AmqpProtocolBuilder useNonPersistentDeliveryMode()` | Delivery mode `1` (default). |
| `matchByMessageId` | `public AmqpProtocolBuilder matchByMessageId()` | Default matcher. |
| `matchByCorrelationId` | `public AmqpProtocolBuilder matchByCorrelationId()` | UUID `correlationId` matcher. |
| `matchByMessage` | `public AmqpProtocolBuilder matchByMessage(Function1<AmqpProtocolMessage, String> extractId)` | Custom matcher. |
| `responseTransform` | `public AmqpProtocolBuilder responseTransform(Function1<AmqpProtocolMessage, AmqpProtocolMessage> ext)` | Transforms reply message before checks. |
| `replyTimeout` | `public AmqpProtocolBuilder replyTimeout(Long timeout)` | Reply timeout in ms. Deprecated, no replacement in `1.x`. |
| `consumerThreadsCount` | `public AmqpProtocolBuilder consumerThreadsCount(Integer threadCount)` | Default `1`. |
| `channelPoolSize` | `public AmqpProtocolBuilder channelPoolSize(Integer size)` | Default `16`. |
| `usePublisherConfirms` | `public AmqpProtocolBuilder usePublisherConfirms()` | Enables publisher confirms (`5000L` ms wait). Deprecated, no replacement in `1.x`. |
| `declare(AmqpQueue)` | `public AmqpProtocolBuilder declare(AmqpQueue q)` | Startup queue declaration (request pool). |
| `declare(AmqpExchange)` | `public AmqpProtocolBuilder declare(AmqpExchange e)` | Startup exchange declaration (request pool). |
| `bindQueue` | `public AmqpProtocolBuilder bindQueue(AmqpQueue q, AmqpExchange e, String routingKey, Map<String, Object> args)` | Startup queue binding (request pool); `args` is required. |
| `replyDeclare(AmqpQueue)` | `public AmqpProtocolBuilder replyDeclare(AmqpQueue q)` | Startup queue declaration (reply pool). |
| `replyDeclare(AmqpExchange)` | `public AmqpProtocolBuilder replyDeclare(AmqpExchange e)` | Startup exchange declaration (reply pool). |
| `replyBindQueue` | `public AmqpProtocolBuilder replyBindQueue(AmqpQueue q, AmqpExchange e, String routingKey, Map<String, Object> args)` | Startup queue binding (reply pool); `args` is required. |
| `protocol()` | `public Protocol protocol()` | Returns underlying Scala `AmqpProtocol` (automatically invoked by Gatling `setUp(...).protocols(amqpConf)`). |

## `javaapi.request`

### `AmqpDslBuilderBase`

| Method | Signature | Returns |
|---|---|---|
| `publish()` | `public PublishDslBuilderExchange publish()` | `PublishDslBuilderExchange` |
| `requestReply()` | `public RequestReplyDslBuilderExchange requestReply()` | `RequestReplyDslBuilderExchange` |
| `consume(queueName)` | `public ConsumeDslBuilder consume(String queueName)` | `ConsumeDslBuilder` |

In the Java API, `consume(String queueName)` takes the queue name directly (unlike Scala `consume.queue(name)`).

### `PublishDslBuilderExchange` & `PublishDslBuilderMessage`

- `topicExchange(String name, String routingKey): PublishDslBuilderMessage`
- `directExchange(String name, String routingKey): PublishDslBuilderMessage`
- `queueExchange(String name): PublishDslBuilderMessage`
- `textMessage(String text): PublishDslBuilder` (uses `io.gatling.core.Predef.configuration().core().charset()`)
- `textMessage(String text, Charset charset): PublishDslBuilder`
- `bytesMessage(byte[] bytes): PublishDslBuilder`
- `bytesMessage(String el): PublishDslBuilder` — evaluates a Gatling EL expression resolving to `byte[]`.

### `RequestReplyDslBuilderExchange` & `RequestReplyDslBuilderMessage`

- `directExchange(String name, String routingKey): RequestReplyDslBuilderMessage`
- `topicExchange(String name, String routingKey): RequestReplyDslBuilderMessage`
- `queueExchange(String name): RequestReplyDslBuilderMessage`
- `replyExchange(String name): RequestReplyDslBuilderMessage`
- `textMessage(String text): RequestReplyDslBuilder`
- `textMessage(String text, Charset charset): RequestReplyDslBuilder`
- `bytesMessage(byte[] bytes): RequestReplyDslBuilder`
- `bytesMessage(String el): RequestReplyDslBuilder`

### `PublishDslBuilder` & `RequestReplyDslBuilder`

Both implement `io.gatling.javaapi.core.ActionBuilder` and share the property setter methods:

- `messageId(String value)`, `priority(Integer value)`, `contentType(String value)`, `contentEncoding(String value)`, `correlationId(String value)`, `replyTo(String value)`, `expiration(String value)`, `timestamp(String value)` (EL expression resolving to `java.util.Date`), `amqpType(String value)`, `userId(String value)`, `appId(String value)`, `clusterId(String value)`
- `header(String key, String value)`
- `headers(Map<String, String> values)`
- `silent()`
- `asScala(): io.gatling.core.action.builder.ActionBuilder`

`RequestReplyDslBuilder` additionally exposes:

- `check(Object... checks)`
- `check(List<Object> checks)`

### `ConsumeDslBuilder`

Implements `io.gatling.javaapi.core.ActionBuilder`:

- `timeout(Long millis): ConsumeDslBuilder`
- `check(Object... checks): ConsumeDslBuilder`
- `check(List<Object> checks): ConsumeDslBuilder`
- `silent(): ConsumeDslBuilder`
- `asScala(): io.gatling.core.action.builder.ActionBuilder`

## `javaapi.check`

- `AmqpCheckType.ResponseCode` — enum implementing `io.gatling.javaapi.core.CheckBuilder.CheckType`.
- `ExtendedCheckBuilder` — returned by `AmqpDsl.responseCode()`; provides `notIn(String... expected)` and `notIn(List<String> expected)` returning `AmqpResponseCodeBuilder`.
- `AmqpChecks.toScalaChecks(List<Object> javaChecks)` — converts Gatling core Java `CheckBuilder` instances (`BodyBytes`, `BodyString`, `Substring`, `XPath`, `JsonPath`, `JmesPath`), `AmqpCheckType.ResponseCode`, and `AmqpCheckTypeWrapper` (`simpleCheck`). Unsupported check types throw `IllegalArgumentException("AMQP DSL doesn't support ...")`.

## Kotlin Usage Notes

Kotlin simulations use the Java API (`org.galaxio.gatling.amqp.javaapi.*`):

- Escape Gatling's `is` check method as `` `is` `` (because `is` is a Kotlin keyword), e.g. ``bodyString().`is`("Message processed")``.
- Import `org.galaxio.gatling.amqp.javaapi.protocol.*` when instantiating `AmqpQueue(...)` or `AmqpExchange(...)`.
- `matchByMessage` and `simpleCheck` accept `scala.Function1<AmqpProtocolMessage, ...>`, which can be written as Kotlin lambdas (`{ msg: AmqpProtocolMessage -> ... }`).
- **Build note:** The repository's Kotlin examples in `src/test/kotlin/` are provided as reference and are not compiled by `build.sbt` (no Kotlin compiler plugin is configured).
