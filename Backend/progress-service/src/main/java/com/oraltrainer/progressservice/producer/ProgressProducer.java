package com.oraltrainer.progressservice.producer;

import com.oraltrainer.progressservice.dto.OralEvent;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

/**
 * Événements de progress-service : progress.alert.raised et attestation.issued.
 */
@Service
public class ProgressProducer {

    private final OralEventPublisher publisher;

    public ProgressProducer(OralEventPublisher publisher) {
        this.publisher = publisher;
    }

    public void publishAlertRaised(Long alertId, Long userId, Long formateurId, String type, String message) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("alertId", alertId);
        if (formateurId != null) payload.put("formateurId", formateurId);
        payload.put("type", type);
        payload.put("message", message);
        publisher.publish(OralEvent.of("progress.alert.raised", "progress-service", userId, payload));
    }

    public void publishAttestationIssued(Long attestationId, Long userId, Long certificationId, String niveau, String codeVerification) {
        publisher.publish(OralEvent.of("attestation.issued", "progress-service", userId, Map.of(
                "attestationId", attestationId,
                "certificationId", certificationId,
                "niveau", niveau,
                "codeVerification", codeVerification)));
    }
}
