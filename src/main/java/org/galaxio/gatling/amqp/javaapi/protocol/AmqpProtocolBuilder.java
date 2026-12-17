package org.galaxio.gatling.amqp.javaapi.protocol;

import io.gatling.core.protocol.Protocol;
import io.gatling.javaapi.core.ProtocolBuilder;
import org.galaxio.gatling.amqp.request.AmqpProtocolMessage;
import static scala.jdk.javaapi.CollectionConverters.asScala;
import scala.Function1;

import java.util.Map;

public class AmqpProtocolBuilder implements ProtocolBuilder{
    private org.galaxio.gatling.amqp.protocol.AmqpProtocolBuilder wrapped;

    public AmqpProtocolBuilder(org.galaxio.gatling.amqp.protocol.AmqpProtocolBuilder wrapped) {
        this.wrapped = wrapped;
    }

    public AmqpProtocolBuilder usePersistentDeliveryMode() {
        this.wrapped = wrapped.usePersistentDeliveryMode();
        return this;
    }

    public AmqpProtocolBuilder useNonPersistentDeliveryMode() {
        this.wrapped = wrapped.useNonPersistentDeliveryMode();
        return this;
    }

    public AmqpProtocolBuilder matchByMessageId() {
        this.wrapped = wrapped.matchByMessageId();
        return this;
    }

    public AmqpProtocolBuilder matchByCorrelationId() {
        this.wrapped = wrapped.matchByCorrelationId();
        return this;
    }

    public AmqpProtocolBuilder matchByMessage(Function1<AmqpProtocolMessage, String> extractId) {
        this.wrapped = wrapped.matchByMessage(extractId);
        return this;
    }

    public AmqpProtocolBuilder responseTransform(Function1<AmqpProtocolMessage, AmqpProtocolMessage> ext) {
        this.wrapped = wrapped.responseTransform(ext);
        return this;
    }

    /**
     * @deprecated replyTimeout(Long) is replaced by a default reply timeout of the protocol in 2.0.
     */
    @Deprecated(since = "1.4.0")
    public AmqpProtocolBuilder replyTimeout(Long timeout) {
        this.wrapped = wrapped.replyTimeout(timeout);
        return this;
    }

    public AmqpProtocolBuilder consumerThreadsCount(Integer threadCount) {
        this.wrapped = wrapped.consumerThreadsCount(threadCount);
        return this;
    }

    public AmqpProtocolBuilder channelPoolSize(Integer size) {
        this.wrapped = wrapped.channelPoolSize(size);
        return this;
    }

    /**
     * @deprecated usePublisherConfirms is replaced in 2.0, where a publish waits for the broker confirm by default.
     */
    @Deprecated(since = "1.4.0")
    public AmqpProtocolBuilder usePublisherConfirms() {
        this.wrapped = wrapped.usePublisherConfirms();
        return this;
    }

    public AmqpProtocolBuilder declare(AmqpQueue q) {

        this.wrapped = wrapped.declare(org.galaxio.gatling.amqp.Predef.queue(
                q.getName(),
                q.getDurable(),
                q.getExclusive(),
                q.getAutoDelete(),
                scala.collection.immutable.Map.from(asScala(q.getArguments()))
        ));
        return this;
    }

    public AmqpProtocolBuilder declare(AmqpExchange e) {
        this.wrapped = wrapped.declare(org.galaxio.gatling.amqp.Predef.exchange(
                e.getName(),
                e.getExchangeType(),
                e.getDurable(),
                e.getAutoDelete(),
                scala.collection.immutable.Map.from(asScala(e.getArguments()))
        ));
        return this;
    }

    public AmqpProtocolBuilder bindQueue(
            AmqpQueue q,
            AmqpExchange e,
            String routingKey,
            Map<String, Object> args
    ) {
        this.wrapped = wrapped.bindQueue(
                org.galaxio.gatling.amqp.Predef.queue(
                        q.getName(),
                        q.getDurable(),
                        q.getExclusive(),
                        q.getAutoDelete(),
                        scala.collection.immutable.Map.from(asScala(q.getArguments()))
                ),
                org.galaxio.gatling.amqp.Predef.exchange(
                        e.getName(),
                        e.getExchangeType(),
                        e.getDurable(),
                        e.getAutoDelete(),
                        scala.collection.immutable.Map.from(asScala(e.getArguments()))
                ),
                routingKey,
                scala.collection.immutable.Map.from(asScala(args))
        );
        return this;
    }

    public AmqpProtocolBuilder replyDeclare(AmqpQueue q) {
        this.wrapped = wrapped.replyDeclare(org.galaxio.gatling.amqp.Predef.queue(
                q.getName(),
                q.getDurable(),
                q.getExclusive(),
                q.getAutoDelete(),
                scala.collection.immutable.Map.from(asScala(q.getArguments()))
        ));
        return this;
    }

    public AmqpProtocolBuilder replyDeclare(AmqpExchange e) {
        this.wrapped = wrapped.replyDeclare(org.galaxio.gatling.amqp.Predef.exchange(
                e.getName(),
                e.getExchangeType(),
                e.getDurable(),
                e.getAutoDelete(),
                scala.collection.immutable.Map.from(asScala(e.getArguments()))
        ));
        return this;
    }

    public AmqpProtocolBuilder replyBindQueue(
            AmqpQueue q,
            AmqpExchange e,
            String routingKey,
            Map<String, Object> args
    ) {
        this.wrapped = wrapped.replyBindQueue(
                org.galaxio.gatling.amqp.Predef.queue(
                        q.getName(),
                        q.getDurable(),
                        q.getExclusive(),
                        q.getAutoDelete(),
                        scala.collection.immutable.Map.from(asScala(q.getArguments()))
                ),
                org.galaxio.gatling.amqp.Predef.exchange(
                        e.getName(),
                        e.getExchangeType(),
                        e.getDurable(),
                        e.getAutoDelete(),
                        scala.collection.immutable.Map.from(asScala(e.getArguments()))
                ),
                routingKey,
                scala.collection.immutable.Map.from(asScala(args))
        );
        return this;
    }

    @Override
    public Protocol protocol() {
        return wrapped.build();
    }
}
