package com.oraltrainer.progressservice.producer;

import com.oraltrainer.progressservice.config.RabbitMQConfig;
import com.oraltrainer.progressservice.dto.OralEvent;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

/**
 * Producteur RabbitMQ de progress-service (publie progress.alert.raised et attestation.issued sur oral.events).
 */
@Service
public class ProgressProducer {

    private final RabbitTemplate rabbitTemplate;

    public ProgressProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publishAlertRaised(Long alertId, Long userId, Long formateurId, String type, String message) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("alertId", alertId);
        if (formateurId != null) payload.put("formateurId", formateurId);
        payload.put("type", type);
        payload.put("message", message);

        OralEvent event = OralEvent.of("progress.alert.raised", "progress-service", userId, payload);
        rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE_ORAL_EVENTS, event.getEventType(), event);
        System.out.println("[RabbitMQ PRODUCER] progress-service ---> " + event.getEventType() + " (alertId=" + alertId + ")");
    }

    public void publishAttestationIssued(Long attestationId, Long userId, Long certificationId, String niveau, String codeVerification) {
        OralEvent event = OralEvent.of(
                "attestation.issued",
                "progress-service",
                userId,
                Map.of(
                        "attestationId", attestationId,
                        "certificationId", certificationId,
                        "niveau", niveau,
                        "codeVerification", codeVerification
                )
        );
        rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE_ORAL_EVENTS, event.getEventType(), event);
        System.out.println("[RabbitMQ PRODUCER] progress-service ---> " + event.getEventType() + " (attestationId=" + attestationId + ")");
    }
}
