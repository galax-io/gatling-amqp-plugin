package org.galaxio.gatling.amqp.javaapi.protocol;

import scala.Option;
import scala.None$;

/**
 * @deprecated The connection factory builder is replaced in 2.0; it will be removed there.
 */
@Deprecated(since = "1.5.0")
public class RabbitMQConnectionFactoryBuilderBase {
    @SuppressWarnings("unchecked")
    private static <T> Option<T> none() {
        return (Option<T>) None$.MODULE$;
    }

    public RabbitMQConnectionFactoryBuilder host(String host) {
        return new RabbitMQConnectionFactoryBuilder(
            org.galaxio.gatling.amqp.protocol.RabbitMQConnectionFactoryBuilder.apply(
                Option.apply(host), none(), none(), none(), none(),
                true, none(), true, none(), none(), none(), false, none()
            )
        );
    }
}
