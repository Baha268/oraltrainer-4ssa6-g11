package com.oraltrainer.recordingservice.producer;

import com.oraltrainer.recordingservice.config.RabbitMQConfig;
import com.oraltrainer.recordingservice.dto.OralEvent;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

/**
 * Producteur RabbitMQ de recording-service (publie recording.analysed et recording.failed sur oral.events).
 */
@Service
public class RecordingProducer {

    private final RabbitTemplate rabbitTemplate;

    public RecordingProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publishRecordingAnalysed(Long recordingId, Long userId, Long exerciseId, Long simulationId, Long etapeId) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("recordingId", recordingId);
        if (exerciseId != null) payload.put("exerciseId", exerciseId);
        if (simulationId != null) payload.put("simulationId", simulationId);
        if (etapeId != null) payload.put("etapeId", etapeId);

        OralEvent event = OralEvent.of("recording.analysed", "recording-service", userId, payload);
        rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE_ORAL_EVENTS, event.getEventType(), event);
        System.out.println("[RabbitMQ PRODUCER] recording-service ---> " + event.getEventType() + " (recordingId=" + recordingId + ")");
    }

    public void publishRecordingFailed(Long recordingId, Long userId, String erreur) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("recordingId", recordingId);
        payload.put("erreur", erreur != null ? erreur : "Erreur de traitement audio");

        OralEvent event = OralEvent.of("recording.failed", "recording-service", userId, payload);
        rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE_ORAL_EVENTS, event.getEventType(), event);
        System.out.println("[RabbitMQ PRODUCER] recording-service ---> " + event.getEventType() + " (recordingId=" + recordingId + ")");
    }
}
