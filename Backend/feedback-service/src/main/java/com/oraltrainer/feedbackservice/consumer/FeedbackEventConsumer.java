package com.oraltrainer.feedbackservice.consumer;

import com.oraltrainer.feedbackservice.config.RabbitMQConfig;
import com.oraltrainer.feedbackservice.dto.OralEvent;
import com.oraltrainer.feedbackservice.entity.Feedback;
import com.oraltrainer.feedbackservice.entity.NiveauCECRL;
import com.oraltrainer.feedbackservice.entity.StatutFeedback;
import com.oraltrainer.feedbackservice.producer.FeedbackProducer;
import com.oraltrainer.feedbackservice.repository.FeedbackRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Consumer RabbitMQ de feedback-service : écoute recording.analysed et génère un feedback idempotent.
 */
@Component
public class FeedbackEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(FeedbackEventConsumer.class);

    private final FeedbackRepository feedbackRepository;
    private final FeedbackProducer feedbackProducer;

    public FeedbackEventConsumer(FeedbackRepository feedbackRepository, FeedbackProducer feedbackProducer) {
        this.feedbackRepository = feedbackRepository;
        this.feedbackProducer = feedbackProducer;
    }

    @RabbitListener(queues = RabbitMQConfig.QUEUE_FEEDBACK_RECORDING)
    @Transactional
    public void onRecordingAnalysed(OralEvent event) {
        if (event == null || event.getPayload() == null) {
            return;
        }
        Map<String, Object> payload = event.getPayload();
        Long recordingId = toLong(payload.get("recordingId"));
        if (recordingId == null) {
            log.warn("---> [RabbitMQ CONSUMER] feedback-service: recordingId manquant dans {}", event.getEventId());
            return;
        }
        if (feedbackRepository.existsByRecordingId(recordingId)) {
            log.info("---> [RabbitMQ CONSUMER] feedback-service: événement déjà traité (idempotent) recordingId={}", recordingId);
            return;
        }

        Feedback draft = new Feedback();
        draft.setUserId(event.getUserId() != null ? event.getUserId() : 1L);
        draft.setRecordingId(recordingId);
        draft.setExerciseId(toLong(payload.get("exerciseId")));
        draft.setSimulationId(toLong(payload.get("simulationId")));
        draft.setScoreGlobal(75.0);
        draft.setNiveauEstime(NiveauCECRL.B2);
        draft.setStatut(StatutFeedback.GENERE);
        draft.setDateGeneration(LocalDateTime.now());

        Feedback saved = feedbackRepository.save(draft);
        log.info("---> [RabbitMQ CONSUMER] feedback-service: feedback généré id={} pour recordingId={} (eventId={})",
                saved.getId(), recordingId, event.getEventId());
        feedbackProducer.publishFeedbackGenerated(saved);
    }

    private Long toLong(Object val) {
        if (val instanceof Number num) {
            return num.longValue();
        }
        if (val != null) {
            try {
                return Long.parseLong(val.toString());
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }
}
