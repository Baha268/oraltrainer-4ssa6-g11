package com.oraltrainer.userservice.producer;

import com.oraltrainer.userservice.dto.OralEvent;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * Événement de user-service : user.registered.
 */
@Service
public class UserProducer {

    private final OralEventPublisher publisher;

    public UserProducer(OralEventPublisher publisher) {
        this.publisher = publisher;
    }

    public void publishUserRegistered(Long userId, String email, String nom, String prenom) {
        publisher.publish(OralEvent.of("user.registered", "user-service", userId,
                Map.of("userId", userId, "email", email, "nom", nom, "prenom", prenom)));
    }
}
