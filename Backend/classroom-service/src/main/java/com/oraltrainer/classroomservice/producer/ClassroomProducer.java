package com.oraltrainer.classroomservice.producer;

import com.oraltrainer.classroomservice.dto.OralEvent;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Événements de classroom-service : class.path.assigned et trainer.comment.added.
 */
@Service
public class ClassroomProducer {

    private final OralEventPublisher publisher;

    public ClassroomProducer(OralEventPublisher publisher) {
        this.publisher = publisher;
    }

    /** apprenantIds : notification-service prévient chaque apprenant actif de la classe. */
    public void publishPathAssigned(Long classeId, Long pathId, Long certificationId, List<Long> subjectIds, Long formateurId, List<Long> apprenantIds) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("classeId", classeId);
        payload.put("pathId", pathId);
        payload.put("certificationId", certificationId);
        payload.put("subjectIds", subjectIds != null ? List.copyOf(subjectIds) : List.of());
        payload.put("formateurId", formateurId);
        payload.put("apprenantIds", apprenantIds);
        publisher.publish(OralEvent.of("class.path.assigned", "classroom-service", formateurId, payload));
    }

    public void publishTrainerCommentAdded(Long classeId, Long commentId, Long apprenantId, Long formateurId, String contenu) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("classeId", classeId);
        payload.put("commentId", commentId);
        payload.put("formateurId", formateurId);
        payload.put("contenu", contenu);
        publisher.publish(OralEvent.of("trainer.comment.added", "classroom-service", apprenantId, payload));
    }
}
