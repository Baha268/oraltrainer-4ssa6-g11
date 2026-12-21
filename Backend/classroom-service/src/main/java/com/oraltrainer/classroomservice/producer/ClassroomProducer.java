package com.oraltrainer.classroomservice.producer;

import com.oraltrainer.classroomservice.config.RabbitMQConfig;
import com.oraltrainer.classroomservice.dto.OralEvent;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * Producteur RabbitMQ de classroom-service (publie class.path.assigned et trainer.comment.added sur oral.events).
 */
@Service
public class ClassroomProducer {

    private final RabbitTemplate rabbitTemplate;

    public ClassroomProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publishPathAssigned(Long classeId, Long pathId, Long certificationId, List<Long> subjectIds, Long formateurId) {
        OralEvent event = OralEvent.of(
                "class.path.assigned",
                "classroom-service",
                formateurId != null ? formateurId : 2L,
                Map.of(
                        "classeId", classeId,
                        "pathId", pathId,
                        "certificationId", certificationId,
                        "subjectIds", subjectIds != null ? subjectIds : List.of()
                )
        );
        rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE_ORAL_EVENTS, event.getEventType(), event);
        System.out.println("[RabbitMQ PRODUCER] classroom-service ---> " + event.getEventType() + " (classeId=" + classeId + ")");
    }

    public void publishTrainerCommentAdded(Long classeId, Long commentId, Long apprenantId, Long formateurId, String contenu) {
        OralEvent event = OralEvent.of(
                "trainer.comment.added",
                "classroom-service",
                apprenantId,
                Map.of(
                        "classeId", classeId,
                        "commentId", commentId,
                        "formateurId", formateurId,
                        "contenu", contenu
                )
        );
        rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE_ORAL_EVENTS, event.getEventType(), event);
        System.out.println("[RabbitMQ PRODUCER] classroom-service ---> " + event.getEventType() + " (commentId=" + commentId + ")");
    }
}
