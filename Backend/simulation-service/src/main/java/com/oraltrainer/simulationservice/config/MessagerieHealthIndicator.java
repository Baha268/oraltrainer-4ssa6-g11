package com.oraltrainer.simulationservice.config;

import org.springframework.amqp.rabbit.connection.Connection;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

/**
 * Indicateur personnalisé « messagerie » de /actuator/health.
 * RabbitMQ arrêté donne UNKNOWN et non DOWN : les API REST restent utilisables,
 * le service doit donc rester visible dans Eureka. Une base arrêtée donne bien DOWN.
 */
@Component("messagerie")
public class MessagerieHealthIndicator implements HealthIndicator {

    private final ConnectionFactory connectionFactory;

    public MessagerieHealthIndicator(ConnectionFactory connectionFactory) {
        this.connectionFactory = connectionFactory;
    }

    @Override
    public Health health() {
        try (Connection connection = connectionFactory.createConnection()) {
            Health.Builder health = connection.isOpen() ? Health.up() : Health.unknown();
            return health.withDetail("exchange", RabbitMQConfig.EXCHANGE_ORAL_EVENTS).build();
        } catch (Exception ex) {
            return Health.unknown()
                    .withDetail("exchange", RabbitMQConfig.EXCHANGE_ORAL_EVENTS)
                    .withDetail("raison", "RabbitMQ injoignable")
                    .build();
        }
    }
}
