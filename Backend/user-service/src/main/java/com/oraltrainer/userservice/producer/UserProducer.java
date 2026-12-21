package com.oraltrainer.userservice.producer;

import com.oraltrainer.userservice.config.RabbitMQConfig;
import com.oraltrainer.userservice.dto.OralEvent;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * Producteur RabbitMQ de user-service (publie user.registered sur oral.events).
 */
@Service
public class UserProducer {

    private final RabbitTemplate rabbitTemplate;

    public UserProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publishUserRegistered(Long userId, String email, String nom, String prenom) {
        OralEvent event = OralEvent.of(
                "user.registered",
                "user-service",
                userId,
                Map.of("userId", userId, "email", email, "nom", nom, "prenom", prenom)
        );
        rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE_ORAL_EVENTS, event.getEventType(), event);
        System.out.println("[RabbitMQ PRODUCER] user-service ---> " + event.getEventType() + " (userId=" + userId + ")");
    }
}
