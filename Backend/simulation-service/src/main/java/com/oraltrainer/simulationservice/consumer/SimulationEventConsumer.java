package com.oraltrainer.simulationservice.consumer;

import com.oraltrainer.simulationservice.config.RabbitMQConfig;
import com.oraltrainer.simulationservice.dto.OralEvent;
import com.oraltrainer.simulationservice.exception.ResourceNotFoundException;
import com.oraltrainer.simulationservice.service.SimulationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Écoute feedback.generated : note l'étape concernée et finalise l'examen blanc quand tout est noté.
 */
@Component
public class SimulationEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(SimulationEventConsumer.class);

    private final SimulationService simulationService;

    public SimulationEventConsumer(SimulationService simulationService) {
        this.simulationService = simulationService;
    }

    @RabbitListener(queues = RabbitMQConfig.QUEUE_SIMULATION_FEEDBACK)
    public void onFeedbackGenerated(OralEvent event) {
        if (event == null || event.getPayload() == null) {
            return;
        }
        Map<String, Object> payload = event.getPayload();
        Long simulationId = toLong(payload.get("simulationId"));
        if (simulationId == null || !(payload.get("scoreGlobal") instanceof Number score)) {
            log.info("[RabbitMQ CONSUMER] simulation-service <--- feedback d'exercice, aucune simulation concernée (eventId={})", event.getEventId());
            return;
        }
        try {
            simulationService.applyFeedback(simulationId, toLong(payload.get("etapeId")), toLong(payload.get("recordingId")), score.doubleValue());
            log.info("[RabbitMQ CONSUMER] simulation-service <--- feedback.generated (simulationId={}, score={}, eventId={})",
                    simulationId, score, event.getEventId());
        } catch (ResourceNotFoundException ex) {
            log.warn("[RabbitMQ CONSUMER] simulation-service : {} (eventId={})", ex.getMessage(), event.getEventId());
        }
    }

    private Long toLong(Object value) {
        return value instanceof Number number ? number.longValue() : null;
    }
}
