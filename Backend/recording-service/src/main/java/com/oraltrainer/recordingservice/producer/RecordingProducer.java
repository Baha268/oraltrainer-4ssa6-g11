package com.oraltrainer.recordingservice.producer;

import com.oraltrainer.recordingservice.dto.OralEvent;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

/**
 * Événements de recording-service : recording.analysed et recording.failed.
 */
@Service
public class RecordingProducer {

    private final OralEventPublisher publisher;

    public RecordingProducer(OralEventPublisher publisher) {
        this.publisher = publisher;
    }

    public void publishRecordingAnalysed(Long recordingId, Long userId, Long exerciseId, Long simulationId, Long etapeId) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("recordingId", recordingId);
        if (exerciseId != null) payload.put("exerciseId", exerciseId);
        if (simulationId != null) payload.put("simulationId", simulationId);
        if (etapeId != null) payload.put("etapeId", etapeId);
        publisher.publish(OralEvent.of("recording.analysed", "recording-service", userId, payload));
    }

    public void publishRecordingFailed(Long recordingId, Long userId, String erreur) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("recordingId", recordingId);
        payload.put("erreur", erreur != null ? erreur : "Erreur de traitement audio");
        publisher.publish(OralEvent.of("recording.failed", "recording-service", userId, payload));
    }
}
