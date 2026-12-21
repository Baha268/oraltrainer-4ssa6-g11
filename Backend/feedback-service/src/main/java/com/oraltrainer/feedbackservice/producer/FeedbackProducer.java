package com.oraltrainer.feedbackservice.producer;

import com.oraltrainer.feedbackservice.config.RabbitMQConfig;
import com.oraltrainer.feedbackservice.dto.OralEvent;
import com.oraltrainer.feedbackservice.entity.Feedback;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

/**
 * Producteur RabbitMQ de feedback-service (publie feedback.generated et feedback.validated sur oral.events).
 */
@Service
public class FeedbackProducer {

    private final RabbitTemplate rabbitTemplate;

    public FeedbackProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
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
        payload.put("scoreGlobal", feedback.getScoreGlobal());
        payload.put("niveauEstime", feedback.getNiveauEstime() != null ? feedback.getNiveauEstime().name() : "B1");
        if (feedback.getValidePar() != null) payload.put("validePar", feedback.getValidePar());

        OralEvent event = OralEvent.of(eventType, "feedback-service", feedback.getUserId(), payload);
        rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE_ORAL_EVENTS, eventType, event);
        System.out.println("[RabbitMQ PRODUCER] feedback-service ---> " + eventType + " (feedbackId=" + feedback.getId() + ")");
    }
}
