# How to connect to RabbitMQ with TLS, recovery, and separate reply brokers

Configure `RabbitMQConnectionFactoryBuilder` and `AmqpProtocolBuilder` to match your broker network topology and concurrency requirements. For all available builder methods and defaults, see the [Scala DSL reference](../reference/scala-dsl.md#connection-factory-configuration) or [Java & Kotlin API reference](../reference/java-kotlin-api.md#javaapiprotocol).

## Configure a single resilient RabbitMQ connection

If your broker runs behind a load balancer or intermittent network, set connection timeouts, heartbeats, and automatic recovery on the connection factory:

### Scala

```scala
val cf = rabbitmq
  .host("broker.example.internal")
  .port(5671)
  .username("perf-user")
  .password("secret")
  .vhost("/load")
  .automaticRecovery(true)
  .topologyRecovery(true)
  .networkRecoveryInterval(5000)
  .connectionTimeout(10000)
  .requestedHeartbeat(60)
  .requestedChannelMax(0)
  .useSslProtocol()

val amqpConf = amqp
  .connectionFactory(cf)
  .channelPoolSize(32)
```

### Java

```java
var cf = rabbitmq()
    .host("broker.example.internal")
    .port(5671)
    .username("perf-user")
    .password("secret")
    .vhost("/load")
    .automaticRecovery(true)
    .topologyRecovery(true)
    .networkRecoveryInterval(5000L)
    .connectionTimeout(10000)
    .requestedHeartbeat(60)
    .requestedChannelMax(0)
    .useSslProtocol()
    .build();

var amqpConf = amqp()
    .connectionFactory(cf)
    .channelPoolSize(32);
```

To pin a specific TLS version, pass the protocol name to `.useSslProtocol("TLSv1.3")`.

## Separate publish and reply brokers

If your system publishes requests to one RabbitMQ broker and receives replies from another, pass both factories to `connectionFactory`:

### Scala

```scala
val publishCf = rabbitmq.host("publish-broker").port(5672).username("guest").password("guest").vhost("/")
val replyCf   = rabbitmq.host("reply-broker").port(5673).username("guest").password("guest").vhost("/")

val amqpConf = amqp
  .connectionFactory(publishCf, replyCf)
  .consumerThreadsCount(8)
```

### Java / Kotlin

Pass `.build()` on each connection factory:

```java
var amqpConf = amqp()
    .connectionFactory(publishCf.build(), replyCf.build())
    .consumerThreadsCount(8);
```

If you need queues or exchanges created on startup for the reply broker, use `.replyDeclare(...)` and `.replyBindQueue(...)` as shown in [How to declare and bind queues and exchanges before a test starts](provision-topology-on-startup.md).

## Size the channel pool and consumer threads

- Raise `.channelPoolSize(n)` above the default (`16`) if concurrent virtual users contend on borrowed channels during `publish` or `consume`.
- Raise `.consumerThreadsCount(n)` above the default (`1`) to increase the RabbitMQ client consumer thread pool and open `n` consumer channels per reply queue for high-throughput `requestReply` simulations.
