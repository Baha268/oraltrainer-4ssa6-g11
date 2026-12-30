package com.oraltrainer.feedbackservice.producer;

import com.oraltrainer.feedbackservice.dto.OralEvent;
import com.oraltrainer.feedbackservice.entity.Feedback;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Événements de feedback-service : feedback.generated et feedback.validated.
 */
@Service
public class FeedbackProducer {

    private final OralEventPublisher publisher;

    public FeedbackProducer(OralEventPublisher publisher) {
        this.publisher = publisher;
    }

    public void publishFeedbackGenerated(Feedback feedback) {
        publish("feedback.generated", feedback);
    }

    public void publishFeedbackValidated(Feedback feedback) {
        publish("feedback.validated", feedback);
    }

    private void publish(String eventType, Feedback feedback) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("feedbackId", feedback.getId());
        payload.put("recordingId", feedback.getRecordingId());
        if (feedback.getExerciseId() != null) payload.put("exerciseId", feedback.getExerciseId());
        if (feedback.getSimulationId() != null) payload.put("simulationId", feedback.getSimulationId());
        if (feedback.getEtapeId() != null) payload.put("etapeId", feedback.getEtapeId());
        if (feedback.getValidePar() != null) payload.put("validePar", feedback.getValidePar());
        payload.put("scoreGlobal", feedback.getScoreGlobal());
        payload.put("niveauEstime", feedback.getNiveauEstime().name());
        // progress-service enregistre une mesure par critère
        Map<String, Double> scores = new LinkedHashMap<>();
        feedback.getScoresCriteres().forEach(sc -> scores.put(sc.getCritere().name(), sc.getScoreRetenu()));
        payload.put("scoresParCritere", scores);
        publisher.publish(OralEvent.of(eventType, "feedback-service", feedback.getUserId(), payload));
    }
}
