# Scala DSL Reference

Entry points and builders for simulations written in Scala.

## Imports

```scala
import io.gatling.core.Predef._
import org.galaxio.gatling.amqp.Predef._
```

`org.galaxio.gatling.amqp.Predef` extends `org.galaxio.gatling.amqp.AmqpDsl`, which mixes in `org.galaxio.gatling.amqp.checks.AmqpCheckSupport`.

## `Predef` / `AmqpDsl` Entry Points

### `amqp` (protocol)

- **Signature:** `def amqp(implicit configuration: GatlingConfiguration): AmqpProtocolBuilderBase.type`
- **Parameters:**
  - `configuration: GatlingConfiguration` — implicit Gatling configuration provided by `io.gatling.core.Predef._`.
- **Returns:** `AmqpProtocolBuilderBase.type`
- **Example:**

```scala
val amqpConf = amqp.connectionFactory(cf)
```

### `amqp(requestName)` (action)

- **Signature:** `def amqp(requestName: Expression[String]): AmqpDslBuilderBase`
- **Parameters:**
  - `requestName: Expression[String]` — Gatling EL expression or function producing the request name shown in Gatling reports.
- **Returns:** `AmqpDslBuilderBase`
- **Example:**

```scala
amqp("publish-order").publish.queueExchange("orders").textMessage("payload")
```

### `rabbitmq` / `rabbitReceiver`

Deprecated since `1.5.0`, see [Deprecated API](compatibility-and-dependencies.md#deprecated-api).

- **Signature:**
  - `def rabbitmq(implicit configuration: GatlingConfiguration): RabbitMQConnectionFactoryBuilderBase.type`
  - `def rabbitReceiver(implicit configuration: GatlingConfiguration): RabbitMQConnectionFactoryBuilderBase.type`
- **Parameters:**
  - `configuration: GatlingConfiguration` — implicit Gatling configuration.
- **Returns:** `RabbitMQConnectionFactoryBuilderBase.type` (`rabbitReceiver` is an alias for `rabbitmq`).
- **Example:**

```scala
val cf = rabbitmq.host("localhost").port(5672).username("guest").password("guest").vhost("/")
```

### `queue`

- **Signature:** `def queue(name: String, durable: Boolean = true, exclusive: Boolean = false, autoDelete: Boolean = true, arguments: Map[String, Any] = Map.empty): AmqpQueue`
- **Parameters:**
  - `name: String` — queue name.
  - `durable: Boolean` — survives broker restart.
  - `exclusive: Boolean` — scoped to the declaring connection and deleted when it closes.
  - `autoDelete: Boolean` — deleted when the last consumer unsubscribes.
  - `arguments: Map[String, Any]` — additional RabbitMQ queue declaration arguments.
- **Returns:** `org.galaxio.gatling.amqp.protocol.AmqpQueue`
- **Defaults:** `durable = true`, `exclusive = false`, `autoDelete = true`, `arguments = Map.empty`.
- **Example:**

```scala
val ordersQueue = queue("orders", durable = true, exclusive = false, autoDelete = false)
```

### `exchange`

- **Signature:** `def exchange(name: String, exchangeType: BuiltinExchangeType, durable: Boolean = true, autoDelete: Boolean = true, arguments: Map[String, Any] = Map.empty): AmqpExchange`
- **Parameters:**
  - `name: String` — exchange name.
  - `exchangeType: com.rabbitmq.client.BuiltinExchangeType` — `DIRECT`, `FANOUT`, `TOPIC`, or `HEADERS`.
  - `durable: Boolean` — survives broker restart.
  - `autoDelete: Boolean` — deleted when all bound queues are unbound.
  - `arguments: Map[String, Any]` — additional RabbitMQ exchange declaration arguments.
- **Returns:** `org.galaxio.gatling.amqp.protocol.AmqpExchange`
- **Defaults:** `durable = true`, `autoDelete = true`, `arguments = Map.empty`.
- **Example:**

```scala
import com.rabbitmq.client.BuiltinExchangeType

val eventsExchange = exchange("events", BuiltinExchangeType.TOPIC, autoDelete = false)
```

### Implicit Conversions

Defined on `AmqpDsl`:

- `amqpProtocolBuilder2amqpProtocol(builder: AmqpProtocolBuilder): AmqpProtocol`
- `amqpPublishDslBuilder2ActionBuilder(builder: PublishDslBuilder): ActionBuilder`
- `amqpRequestReplyDslBuilder2ActionBuilder(builder: RequestReplyDslBuilder): ActionBuilder`
- `amqpConsumeDslBuilder2ActionBuilder(builder: ConsumeDslBuilder): ActionBuilder`
- `rabbitMQ2ConnectionFactory(builder: RabbitMQConnectionFactoryBuilder): ConnectionFactory` (deprecated since `1.5.0`)

## Connection Factory Configuration

Defined in `org.galaxio.gatling.amqp.protocol`. `connectionFactory(...)` accepts any `com.rabbitmq.client.ConnectionFactory`; the builder below, including both `useSslProtocol` methods, is deprecated since `1.5.0`, see [Deprecated API](compatibility-and-dependencies.md#deprecated-api).

### `RabbitMQConnectionFactoryBuilderBase`

#### `host`

- **Signature:** `def host(host: String): RabbitMQConnectionFactoryBuilder`
- **Parameters:** `host: String` — broker hostname or IP.
- **Returns:** `RabbitMQConnectionFactoryBuilder`

#### `default`

- **Signature:** `def default: RabbitMQConnectionFactoryBuilder`
- **Returns:** `RabbitMQConnectionFactoryBuilder` with all builder fields at defaults (RabbitMQ client defaults apply for unset host/port/credentials/vhost).

### `RabbitMQConnectionFactoryBuilder`

| Method | Signature | Default | Effect |
|---|---|---|---|
| `username` | `def username(rabbitUsername: String): RabbitMQConnectionFactoryBuilder` | `None` | Sets `ConnectionFactory.setUsername`. |
| `password` | `def password(rabbitPassword: String): RabbitMQConnectionFactoryBuilder` | `None` | Sets `ConnectionFactory.setPassword`. |
| `port` | `def port(rabbitPort: Int): RabbitMQConnectionFactoryBuilder` | `None` | Sets `ConnectionFactory.setPort`. |
| `vhost` | `def vhost(rabbitVHost: String): RabbitMQConnectionFactoryBuilder` | `None` | Sets `ConnectionFactory.setVirtualHost`. |
| `automaticRecovery` | `def automaticRecovery(enabled: Boolean): RabbitMQConnectionFactoryBuilder` | `true` | Sets `ConnectionFactory.setAutomaticRecoveryEnabled`. |
| `networkRecoveryInterval` | `def networkRecoveryInterval(millis: Long): RabbitMQConnectionFactoryBuilder` | `None` | Sets `ConnectionFactory.setNetworkRecoveryInterval`. |
| `topologyRecovery` | `def topologyRecovery(enabled: Boolean): RabbitMQConnectionFactoryBuilder` | `true` | Sets `ConnectionFactory.setTopologyRecoveryEnabled`. |
| `connectionTimeout` | `def connectionTimeout(millis: Int): RabbitMQConnectionFactoryBuilder` | `None` | Sets `ConnectionFactory.setConnectionTimeout`. |
| `requestedHeartbeat` | `def requestedHeartbeat(seconds: Int): RabbitMQConnectionFactoryBuilder` | `None` | Sets `ConnectionFactory.setRequestedHeartbeat`. |
| `requestedChannelMax` | `def requestedChannelMax(max: Int): RabbitMQConnectionFactoryBuilder` | `None` | Sets `ConnectionFactory.setRequestedChannelMax`. |
| `useSslProtocol()` | `def useSslProtocol(): RabbitMQConnectionFactoryBuilder` | `useSsl = false` | Deprecated. Enables default TLS via `ConnectionFactory.useSslProtocol()`. |
| `useSslProtocol(protocol)` | `def useSslProtocol(protocol: String): RabbitMQConnectionFactoryBuilder` | `sslProtocol = None` | Deprecated. Enables TLS with the named protocol (e.g. `"TLSv1.3"`). |
| `build` | `def build: ConnectionFactory` | — | Builds `com.rabbitmq.client.ConnectionFactory`. |

## Protocol Configuration

Defined in `org.galaxio.gatling.amqp.protocol`.

### `AmqpProtocolBuilderBase`

- **Signature:**
  - `def connectionFactory(cf: ConnectionFactory): AmqpProtocolBuilder`
  - `def connectionFactory(requestConnectionFactory: ConnectionFactory, replyConnectionFactory: ConnectionFactory): AmqpProtocolBuilder`
- **Parameters:**
  - `cf` — connection factory used for both publish/consume and reply pools.
  - `requestConnectionFactory` — connection factory for publishing and `consume` actions.
  - `replyConnectionFactory` — connection factory for `requestReply` response consumers.
- **Returns:** `AmqpProtocolBuilder`

### `AmqpProtocolBuilder`

| Method | Signature | Default | Effect |
|---|---|---|---|
| `usePersistentDeliveryMode` | `def usePersistentDeliveryMode: AmqpProtocolBuilder` | `NonPersistent()` (`1`) | Sets AMQP delivery mode `2` (`Persistent`). |
| `useNonPersistentDeliveryMode` | `def useNonPersistentDeliveryMode: AmqpProtocolBuilder` | `NonPersistent()` (`1`) | Sets AMQP delivery mode `1` (`NonPersistent`). |
| `matchByMessageId` | `def matchByMessageId: AmqpProtocolBuilder` | `MessageIdMessageMatcher` | Matches replies using `messageId`. |
| `matchByCorrelationId` | `def matchByCorrelationId: AmqpProtocolBuilder` | `MessageIdMessageMatcher` | Generates a UUID `correlationId` on request and matches replies using `correlationId`. |
| `matchByMessage` | `def matchByMessage(extractId: AmqpProtocolMessage => String): AmqpProtocolBuilder` | `MessageIdMessageMatcher` | Matches replies using `AmqpProtocolMessageMatcher(extractId)`. |
| `responseTransform` | `def responseTransform(ext: AmqpProtocolMessage => AmqpProtocolMessage): AmqpProtocolBuilder` | `None` | Transforms received `requestReply` response messages before checks run. |
| `replyTimeout` | `def replyTimeout(timeout: Long): AmqpProtocolBuilder` | `None` (`0L` — disabled) | Sets `requestReply` timeout in milliseconds. Values `<= 0` disable timeout scanning. Deprecated since `1.5.0`, no replacement in `1.x`. |
| `consumerThreadsCount` | `def consumerThreadsCount(threadCount: Int): AmqpProtocolBuilder` | `1` | Sets executor threads per `AmqpConnectionPool` and consumer channels created per reply queue in `TrackerPool`. |
| `channelPoolSize` | `def channelPoolSize(size: Int): AmqpProtocolBuilder` | `16` | Sets `maxTotal` on Commons Pool `GenericObjectPool` for both request and reply pools. |
| `usePublisherConfirms` | `def usePublisherConfirms: AmqpProtocolBuilder` | `false` | Enables `confirmSelect()` on request-pool channels and calls `waitForConfirmsOrDie(5000L)` after `basicPublish`. Deprecated since `1.5.0`, no replacement in `1.x`. |
| `declare(q)` | `def declare(q: AmqpQueue): AmqpProtocolBuilder` | `Nil` | Appends `QueueDeclare(q)` to `initActions` (executed on the request pool at startup). |
| `declare(e)` | `def declare(e: AmqpExchange): AmqpProtocolBuilder` | `Nil` | Appends `ExchangeDeclare(e)` to `initActions` (executed on the request pool at startup). |
| `bindQueue` | `def bindQueue(q: AmqpQueue, e: AmqpExchange, routingKey: String, args: Map[String, Any] = Map.empty): AmqpProtocolBuilder` | `Nil` | Appends `BindQueue(q.name, e.name, routingKey, args)` to `initActions`. |
| `replyDeclare(q)` | `def replyDeclare(q: AmqpQueue): AmqpProtocolBuilder` | `Nil` | Appends `QueueDeclare(q)` to `replyInitActions` (executed on the reply pool at startup). |
| `replyDeclare(e)` | `def replyDeclare(e: AmqpExchange): AmqpProtocolBuilder` | `Nil` | Appends `ExchangeDeclare(e)` to `replyInitActions` (executed on the reply pool at startup). |
| `replyBindQueue` | `def replyBindQueue(q: AmqpQueue, e: AmqpExchange, routingKey: String, args: Map[String, Any] = Map.empty): AmqpProtocolBuilder` | `Nil` | Appends `BindQueue(q.name, e.name, routingKey, args)` to `replyInitActions`. |
| `build` | `def build: AmqpProtocol` | — | Builds `AmqpProtocol`. |

- **Errors / Exceptions:**
  - `AmqpProtocol.amqpProtocolKey.defaultProtocolValue` throws `IllegalStateException("Can't provide a default value for AmqpProtocol")` if a simulation uses an AMQP action without `.protocols(...)`.
  - Any exception thrown by `initActions` or `replyInitActions` invalidates the initialization channel and propagates on simulation startup.

## Actions and Request Builders

Defined in `org.galaxio.gatling.amqp.request`.

### `AmqpDslBuilderBase`

| Method | Signature | Returns |
|---|---|---|
| `publish` | `def publish(implicit configuration: GatlingConfiguration): PublishDslBuilderExchange` | `PublishDslBuilderExchange` |
| `requestReply` | `def requestReply(implicit configuration: GatlingConfiguration): RequestReplyDslBuilderExchange` | `RequestReplyDslBuilderExchange` |
| `consume` | `def consume(implicit configuration: GatlingConfiguration): ConsumeDslBuilderQueue` | `ConsumeDslBuilderQueue` |

### Publish Flow

1. **`PublishDslBuilderExchange`** (selects destination exchange/queue):
   - `def topicExchange(name: Expression[String], routingKey: Expression[String]): PublishDslBuilderMessage`
   - `def directExchange(name: Expression[String], routingKey: Expression[String]): PublishDslBuilderMessage`
   - `def queueExchange(name: Expression[String]): PublishDslBuilderMessage` — publishes to the default exchange `""` with `name` as the routing key.
2. **`PublishDslBuilderMessage`** (selects payload):
   - `def textMessage(text: Expression[String], charset: Charset = configuration.core.charset): PublishDslBuilder`
   - `def bytesMessage(bytes: Expression[Array[Byte]]): PublishDslBuilder`
3. **`PublishDslBuilder`** (sets properties and builds `ActionBuilder`):
   - All [AMQP message properties](checks-and-properties.md#amqp-message-properties)
   - `def silent: PublishDslBuilder` — suppresses `statsEngine.logResponse` (default `false`).
   - `def build(): ActionBuilder`

- **Errors / Exceptions:**
  - Failed destination resolution throws `IllegalStateException("Failed to resolve AMQP destination: ...")` inside `AmqpPublisher.publish`.
  - Any `Throwable` during `Publish.publishAndLogMessage` logs a `KO` with response code `"500"` and the broker's reason (unless `.silent`) and passes `session.markAsFailed` to `next`.

### Request-Reply Flow

1. **`RequestReplyDslBuilderExchange`** (selects request destination):
   - `def directExchange(name: Expression[String], routingKey: Expression[String]): RequestReplyDslBuilderMessage`
   - `def topicExchange(name: Expression[String], routingKey: Expression[String]): RequestReplyDslBuilderMessage`
   - `def queueExchange(name: Expression[String]): RequestReplyDslBuilderMessage`
   - `def destination(dest: AmqpExchange): RequestReplyDslBuilderMessage`
2. **`RequestReplyDslBuilderMessage`** (selects reply queue and payload):
   - `def replyExchange(name: Expression[String]): RequestReplyDslBuilderMessage` — sets the reply queue name (default `AmqpQueueExchange("")`).
   - `def textMessage(text: Expression[String], charset: Charset = configuration.core.charset): RequestReplyDslBuilder`
   - `def bytesMessage(bytes: Expression[Array[Byte]]): RequestReplyDslBuilder`
3. **`RequestReplyDslBuilder`** (sets properties, checks, and builds `ActionBuilder`):
   - All [AMQP message properties](checks-and-properties.md#amqp-message-properties)
   - `def check(checks: AmqpCheck*): RequestReplyDslBuilder`
   - `def silent: RequestReplyDslBuilder` — suppresses `statsEngine.logResponse` (default `false`).
   - `def build(): ActionBuilder`

- **Errors / Exceptions:**
  - Reply destination resolution failure, a reply queue that cannot be subscribed to (for example, it does not exist) or publish `Throwable` logs `KO` with response code `"500"` and the broker's reason (unless `.silent`) and marks the session failed. If the subscription fails, the request is not published.
  - Exceeding `replyTimeout` logs `KO` with no response code and message `"Reply timeout after <elapsed>ms (limit: <replyTimeout>ms)"` (unless `.silent`) and marks the session failed.
  - Check failure logs `KO` with `message.responseCode` and the check failure message (unless `.silent`), and marks the session failed.

### Consume Flow

1. **`ConsumeDslBuilderQueue`**:
   - `def queue(name: Expression[String]): ConsumeDslBuilder`
2. **`ConsumeDslBuilder`**:
   - `def timeout(millis: Long): ConsumeDslBuilder` — poll timeout in milliseconds (default `5000L` in `ConsumeAttributes`; internal poll interval is `100L` ms).
   - `def check(checks: AmqpCheck*): ConsumeDslBuilder`
   - `def silent: ConsumeDslBuilder` — suppresses `statsEngine.logResponse` (default `false`).
   - `def build(): ActionBuilder`

- **Behavior & Errors:**
  - `Consume` polls via `channel.basicGet(queueName, true)` (auto-ack).
  - If no message arrives before `timeout`, logs `KO` with no response code and message `"No message in queue within <timeout>ms"` (unless `.silent`) and marks the session failed.
  - Any `Throwable` during `basicGet` logs `KO` with response code `"500"` and the broker's reason (unless `.silent`) and marks the session failed.
