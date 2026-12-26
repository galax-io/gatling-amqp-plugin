# Message Properties, Matchers, and Checks Reference

Reference for `AmqpMessageProperties`, `AmqpProtocolMessage`, reply matchers, and `AmqpCheckSupport`.

## AMQP Message Properties

Defined in `org.galaxio.gatling.amqp.request.AmqpMessageProperties` and exposed on both `PublishDslBuilder` and `RequestReplyDslBuilder`. Every property accepts a Gatling Expression Language (EL) expression (or `Expression[T]` in Scala), except Java `priority(Integer)`.

| DSL Method | AMQP `BasicProperties` Field | Scala Parameter Type | Java Parameter Type | Notes |
|---|---|---|---|---|
| `contentType` | `contentType` | `Expression[String]` | `String` (EL) | MIME content type. |
| `contentEncoding` | `contentEncoding` | `Expression[String]` | `String` (EL) | Character encoding used by `AmqpMessagePreparer` when decoding payloads. |
| `priority` | `priority` | `Expression[Int]` | `Integer` | Message priority (`0`–`9` in AMQP). |
| `correlationId` | `correlationId` | `Expression[String]` | `String` (EL) | Overwritten when `matchByCorrelationId` is active. |
| `replyTo` | `replyTo` | `Expression[String]` | `String` (EL) | AMQP `reply-to` property. |
| `expiration` | `expiration` | `Expression[String]` | `String` (EL) | Per-message TTL in milliseconds as a string. |
| `messageId` | `messageId` | `Expression[String]` | `String` (EL) | Message identifier. |
| `timestamp` | `timestamp` | `Expression[Date]` | `String` (EL -> `java.util.Date`) | Message timestamp. |
| `amqpType` | `type` | `Expression[String]` | `String` (EL) | Message type name. |
| `userId` | `userId` | `Expression[String]` | `String` (EL) | Validated by RabbitMQ against the authenticated connection user. |
| `appId` | `appId` | `Expression[String]` | `String` (EL) | Application identifier. |
| `clusterId` | `clusterId` | `Expression[String]` | `String` (EL) | Cluster identifier. |
| `header` | `headers` entry | `(key: String, value: Expression[String])` | `(String key, String value)` | Adds a single header entry. |
| `headers` | `headers` map | `(String, Expression[String])*` | `Map<String, String>` | Adds multiple header entries. |

`deliveryMode` is configured on `AmqpProtocolBuilder` (`useNonPersistentDeliveryMode` = `1`, `usePersistentDeliveryMode` = `2`), not per request. `AmqpAction.sendRequest` writes `components.protocol.deliveryMode.mode` onto `AMQP.BasicProperties` before publishing.

If any property expression fails to evaluate against the Gatling `Session`, `AmqpMessageProperties.toBasicProperties` returns a Gatling `Failure` and the action does not publish.

## `AmqpProtocolMessage`

Defined in `org.galaxio.gatling.amqp.request.AmqpProtocolMessage`:

```scala
case class AmqpProtocolMessage(
    amqpProperties: AMQP.BasicProperties,
    payload: Array[Byte],
    responseCode: Option[String] = None,
)
```

| Member | Signature | Returns |
|---|---|---|
| `amqpProperties` | `val amqpProperties: AMQP.BasicProperties` | RabbitMQ `BasicProperties`. |
| `payload` | `val payload: Array[Byte]` | Raw message body bytes. |
| `responseCode` | `val responseCode: Option[String]` | Optional response code (default `None`). |
| `correlationId` | `def correlationId: String` | `amqpProperties.getCorrelationId` (may be `null`). |
| `correlationId(newValue)` | `def correlationId(newValue: String): AmqpProtocolMessage` | Copy with updated `correlationId`. |
| `messageId` | `def messageId: String` | `amqpProperties.getMessageId` (may be `null`). |
| `messageId(newValue)` | `def messageId(newValue: String): AmqpProtocolMessage` | Copy with updated `messageId`. |

## Delivery Modes and Message Matchers

Defined in `org.galaxio.gatling.amqp.protocol`:

### `DeliveryMode`

- `NonPersistent(mode: Int = 1)` — default on `AmqpProtocolBuilder`.
- `Persistent(mode: Int = 2)`.

### `AmqpMessageMatcher`

| Implementation | Protocol DSL | `prepareRequest` | `requestMatchId` | `responseMatchId` |
|---|---|---|---|---|
| `MessageIdMessageMatcher` | `matchByMessageId` (default) | Unchanged | `msg.messageId` | `msg.messageId` |
| `CorrelationIdMessageMatcher` | `matchByCorrelationId` | Sets `correlationId` to `FastUUID.toString(UUID.randomUUID)` | `msg.correlationId` | `msg.correlationId` |
| `AmqpProtocolMessageMatcher(extractId)` | `matchByMessage(extractId)` | Unchanged | `extractId(msg)` | `extractId(msg)` |

## Checks

Checks are available on `RequestReplyDslBuilder` and `ConsumeDslBuilder` (not on `PublishDslBuilder`).

### Supported Check Types

Materialized by `org.galaxio.gatling.amqp.checks.AmqpCheckMaterializer` (Scala) and `org.galaxio.gatling.amqp.javaapi.check.AmqpChecks` (Java/Kotlin):

| Check | Scala DSL | Java / Kotlin DSL | Prepared Type | Notes |
|---|---|---|---|---|
| Body string | `bodyString` | `bodyString()` | `String` | Empty payload maps to `""`. |
| Body bytes | `bodyBytes` | `bodyBytes()` | `Array[Byte]` | Empty payload maps to `Array.emptyByteArray`. |
| Substring | `substring(pattern)` | `substring(pattern)` | `String` | Searches decoded body string. |
| JSONPath | `jsonPath(path)` | `jsonPath(path)` | `JsonNode` | Uses `ByteArrayInputStream` above 200,000 bytes. |
| JMESPath | `jmesPath(path)` | `jmesPath(path)` | `JsonNode` | Uses same JSON preparer as `jsonPath`. |
| XPath | `xpath(expr)` | `xpath(expr)` | `XdmNode` | Parses payload via `XmlParsers.parse`. |
| Response code | `responseCode` | `responseCode()` | `AmqpProtocolMessage` | Reads `AmqpProtocolMessage.responseCode`; supports `.notIn(...)`. |
| Simple check | `simpleCheck(f)` | `simpleCheck(f)` | `AmqpProtocolMessage` | Fails with `"AMQP check failed"` when `f(msg)` returns `false`. |
| Conditional check | `checkIf(cond)(check)` | — | Any `AmqpCheck` | Supported in Scala via `amqpUntypedConditionalCheckWrapper` and `amqpTypedConditionalCheckWrapper`. |

### Charset Resolution (`AmqpMessagePreparer`)

For string, JSON, and XML checks, `AmqpMessagePreparer` resolves the charset from `msg.amqpProperties.getContentEncoding`; if `contentEncoding` is null or invalid, it falls back to `GatlingConfiguration.core.charset`.

### `responseCode` Check

Defined in `org.galaxio.gatling.amqp.checks.AmqpResponseCodeCheckBuilder`:

- `responseCode` extracts `prepared.responseCode` (`Option[String]`).
- Adds `.notIn(expected: Expression[Seq[String]])` and `.notIn(expected: String*)` (Java: `notIn(String...)` and `notIn(List<String>)`) on top of Gatling's `CheckBuilder.Find.Default`.
- When `responseCode` is `None`, `NotInMatcher` fails with `Validator.FoundNothingFailure`.
- The plugin does not fill `responseCode` from AMQP. In `requestReply`, set it with `.responseTransform(...)` on the protocol; `consume` does not apply the transform, so this check always fails there.
