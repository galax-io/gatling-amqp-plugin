# About message correlation and action lifecycle

Why `gatling-amqp-plugin` models `publish`, `requestReply`, and `consume` differently, and how reply matching, timeouts, and error propagation preserve Gatling's non-blocking execution model.

## Why reply routing is queue-based and shared

In AMQP 0-9-1, replies arrive asynchronously over consumer channels rather than on the TCP socket that sent the request. Creating a dedicated exclusive queue and consumer per virtual user would multiply broker queue state and consumer churn as concurrency rises. Instead, `TrackerPool` maintains one shared `AmqpMessageTracker`—backed by an `AmqpMessageTrackerActor` and `consumerThreadsCount` RabbitMQ consumer channels—per reply queue name.

When a `RequestReply` action executes, it resolves the reply queue name, takes the queue's subscription from `TrackerPool` and increments its pending counter in one step, registers the request in the queue's `AmqpMessageTrackerActor`, and publishes it. Because the request is registered first, a reply that arrives before publishing ends (for example, before the publisher confirm) still completes it. The response time is counted from the end of publishing, so such a reply is recorded with `0` ms. Incoming deliveries on the reply queue are converted to `AmqpProtocolMessage`, optionally passed through `responseTransformer`, and dispatched to the tracker actor as `MessageConsumed`. Because reply tracking is keyed by queue name and coordinated by an actor, virtual-user threads never block waiting on broker responses. When the last pending request on a reply queue finishes, times out, or fails to publish, `TrackerPool` cancels the consumer tags and closes those consumer channels automatically.

## Trade-offs among reply matchers

Because many virtual users share a single reply queue, the plugin needs an unambiguous correlation key (`matchId`) to pair each incoming delivery with the waiting Gatling `Session`:

- **`MessageIdMessageMatcher` (default)** reads `msg.messageId` from both the outgoing request and the incoming reply. It leaves outgoing properties untouched, which fits brokers or services that copy `messageId` directly onto replies. The trade-off is that your simulation must explicitly populate a unique `.messageId(...)` per request; leaving it unset yields a `null` key and causes collisions or missed matches.
- **`CorrelationIdMessageMatcher`** overwrites the request's `correlationId` with a freshly generated UUID (`FastUUID`) during `prepareRequest` and reads `correlationId` from both sides. This relieves the simulation from generating unique IDs manually, at the cost of replacing any `.correlationId(...)` property you set on the request builder.
- **`AmqpProtocolMessageMatcher`** delegates extraction to a user-supplied function (`AmqpProtocolMessage => String`) invoked on both the outgoing request and the incoming reply. This supports legacy services that correlate via custom headers or payload fields, though your extractor must be pure and deterministic across both message directions.

## Why `replyTimeout` defaults to disabled

On `AmqpProtocolBuilder`, `replyTimeout` starts as `None`, which `RequestReply` converts to `0L`. `AmqpMessageTrackerActor` only schedules its periodic 1,000 ms `TimeoutScan` when `replyTimeout > 0`.

Leaving timeout scanning off by default avoids background timer overhead when simulations control duration externally (for example, with Gatling's `maxDuration`) or when every request is expected to receive a prompt response during short functional runs. In sustained load tests, however, an unconfigured `replyTimeout` means a dropped message stays in the tracker's in-memory map until the simulation ends, distorting active-user counts and masking lost replies. Setting `.replyTimeout(...)` explicitly turns on periodic expiration so missing replies fail as `KO` rather than hanging silently.

Note also that `TimeoutScan` runs at a 1-second cadence rather than per-message timers: a request with a short timeout is expired on the first scan after `now - sent > replyTimeout`, keeping timer overhead constant regardless of request rate.

## Why `consume` polls non-blockingly instead of using `basicConsume`

Unlike `requestReply`, which attaches long-lived `basicConsume` listeners to a reply queue, `Consume` models an on-demand step that pulls a single message from an arbitrary queue within a bounded window (`timeout`, defaulting to `5000` ms).

Rather than blocking a Gatling thread with `QueueingConsumer` or spinning up and tearing down a `basicConsume` subscription per virtual-user step, `Consume` borrows a channel from `connectionPublishPool`, issues a single `channel.basicGet(queueName, true)` (auto-ack), and immediately returns the channel to the pool. If the queue is empty and time remains before the deadline, it reschedules itself on Gatling's `Scheduler` at 100 ms intervals. This keeps channel borrow durations sub-millisecond and frees both channels and threads between polls, at the trade-off of up to 100 ms polling latency when messages arrive slightly after an empty check—and auto-acknowledgement as soon as `basicGet` retrieves the frame, even if a subsequent Gatling check fails.

## Why every broker failure surfaces as a Gatling `KO`

Silent swallows in a load generator produce misleadingly clean reports. Across all three actions (`Publish`, `RequestReply`, and `Consume`), any broker exception (including a missing reply queue), destination-resolution error, publisher-confirm timeout (`5000` ms), reply timeout, consume timeout, or check failure logs a `KO` response to `StatsEngine` (unless the action was explicitly marked `.silent`) and advances the workflow with `session.markAsFailed`. This ensures Gatling assertions and scenario error branches (`exitHereIfFailed`) always reflect real broker behavior.

For step-by-step usage of these mechanisms, see [How to test request-reply flows](../how-to/test-request-reply-flows.md) and [How to consume queued messages and validate payloads](../how-to/consume-and-validate-queues.md).
