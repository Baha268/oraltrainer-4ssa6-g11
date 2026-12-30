package com.oraltrainer.contentservice.producer;

import com.oraltrainer.contentservice.dto.OralEvent;
import com.oraltrainer.contentservice.entity.Exercice;
import com.oraltrainer.contentservice.entity.SujetOral;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * Événements de content-service : exercise.published et subject.published.
 * Le catalogue ne connaît pas les apprenants : c'est notification-service qui trouve qui prévenir.
 */
@Service
public class ContentProducer {

    private final OralEventPublisher publisher;

    public ContentProducer(OralEventPublisher publisher) {
        this.publisher = publisher;
    }

    public void publishExercisePublished(Exercice exercice) {
        publisher.publish(OralEvent.of("exercise.published", "content-service", null, Map.of(
                "exerciseId", exercice.getId(), "titre", exercice.getTitre(), "niveau", exercice.getNiveau().name())));
    }

    public void publishSubjectPublished(SujetOral sujet) {
        publisher.publish(OralEvent.of("subject.published", "content-service", null, Map.of(
                "subjectId", sujet.getId(), "titre", sujet.getTitre(), "certificationId", sujet.getCertification().getId())));
    }
}
