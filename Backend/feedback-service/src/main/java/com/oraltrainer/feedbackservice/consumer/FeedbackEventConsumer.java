package com.oraltrainer.feedbackservice.consumer;

import com.oraltrainer.feedbackservice.config.RabbitMQConfig;
import com.oraltrainer.feedbackservice.dto.OralEvent;
import com.oraltrainer.feedbackservice.entity.Feedback;
import com.oraltrainer.feedbackservice.service.FeedbackService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;

/**
 * Écoute recording.analysed et génère le feedback de l'enregistrement.
 * En cas de panne d'un service distant, l'exception fait rejouer le message, puis l'envoie dans la DLQ.
 */
@Component
public class FeedbackEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(FeedbackEventConsumer.class);

    private final FeedbackService feedbackService;

    public FeedbackEventConsumer(FeedbackService feedbackService) {
        this.feedbackService = feedbackService;
    }

    @RabbitListener(queues = RabbitMQConfig.QUEUE_FEEDBACK_RECORDING)
    public void onRecordingAnalysed(OralEvent event) {
        if (event == null || event.getPayload() == null) {
            return;
        }
        Map<String, Object> payload = event.getPayload();
        Long recordingId = toLong(payload.get("recordingId"));
        if (recordingId == null || event.getUserId() == null) {
            log.warn("[RabbitMQ CONSUMER] feedback-service : recordingId ou userId manquant (eventId={})", event.getEventId());
            return;
        }
        Optional<Feedback> feedback = feedbackService.generate(recordingId, event.getUserId(),
                toLong(payload.get("exerciseId")), toLong(payload.get("simulationId")), toLong(payload.get("etapeId")));
        feedback.ifPresentOrElse(
                fb -> log.info("[RabbitMQ CONSUMER] feedback-service <--- recording.analysed : feedback id={} note={}/20 niveau={} (recordingId={}, eventId={})",
                        fb.getId(), fb.getScoreGlobal(), fb.getNiveauEstime(), recordingId, event.getEventId()),
                () -> log.info("[RabbitMQ CONSUMER] feedback-service <--- recording.analysed : déjà traité ou sans donnée (recordingId={}, eventId={})",
                        recordingId, event.getEventId()));
    }

    private Long toLong(Object value) {
        return value instanceof Number number ? number.longValue() : null;
    }
}
