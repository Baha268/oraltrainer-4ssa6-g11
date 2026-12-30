package com.oraltrainer.progressservice.consumer;

import com.oraltrainer.progressservice.config.RabbitMQConfig;
import com.oraltrainer.progressservice.dto.OralEvent;
import com.oraltrainer.progressservice.entity.Competence;
import com.oraltrainer.progressservice.entity.NiveauCECRL;
import com.oraltrainer.progressservice.entity.SourceScore;
import com.oraltrainer.progressservice.service.ProgressService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.Map;

/**
 * Écoute feedback.generated, feedback.validated et simulation.completed pour tenir la progression à jour.
 */
@Component
public class ProgressEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(ProgressEventConsumer.class);

    private final ProgressService progressService;

    public ProgressEventConsumer(ProgressService progressService) {
        this.progressService = progressService;
    }

    @RabbitListener(queues = RabbitMQConfig.QUEUE_PROGRESS_EVENTS)
    public void onOralEvent(OralEvent event) {
        if (event == null || event.getEventType() == null || event.getUserId() == null || event.getPayload() == null) {
            log.warn("[RabbitMQ CONSUMER] progress-service : événement incomplet ignoré");
            return;
        }
        Long userId = event.getUserId();
        Map<String, Object> payload = event.getPayload();
        Long feedbackId = payload.get("feedbackId") instanceof Number id ? id.longValue() : null;

        switch (event.getEventType()) {
            case "feedback.generated" -> {
                SourceScore source = payload.get("simulationId") != null ? SourceScore.SIMULATION : SourceScore.EXERCICE;
                boolean recorded = progressService.recordFeedback(userId, feedbackId, event.getEventId(), source, readScores(payload));
                log.info("[RabbitMQ CONSUMER] progress-service <--- feedback.generated (userId={}, feedbackId={}, nouveau={}, eventId={})",
                        userId, feedbackId, recorded, event.getEventId());
            }
            case "feedback.validated" -> {
                progressService.applyValidatedScores(userId, feedbackId, readScores(payload));
                log.info("[RabbitMQ CONSUMER] progress-service <--- feedback.validated (userId={}, feedbackId={}, eventId={})",
                        userId, feedbackId, event.getEventId());
            }
            case "simulation.completed" -> {
                NiveauCECRL niveau = NiveauCECRL.valueOf(String.valueOf(payload.get("niveauEstime")));
                progressService.applySimulationResult(userId, niveau);
                log.info("[RabbitMQ CONSUMER] progress-service <--- simulation.completed (userId={}, niveau={}, eventId={})",
                        userId, niveau, event.getEventId());
            }
            default -> log.info("[RabbitMQ CONSUMER] progress-service : {} ignoré", event.getEventType());
        }
    }

    private Map<Competence, Double> readScores(Map<String, Object> payload) {
        Map<Competence, Double> scores = new EnumMap<>(Competence.class);
        if (payload.get("scoresParCritere") instanceof Map<?, ?> raw) {
            raw.forEach((critere, note) -> {
                if (note instanceof Number value) {
                    scores.put(Competence.valueOf(critere.toString()), value.doubleValue());
                }
            });
        }
        return scores;
    }
}
