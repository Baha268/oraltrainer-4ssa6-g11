package com.oraltrainer.simulationservice.producer;

import com.oraltrainer.simulationservice.config.RabbitMQConfig;
import com.oraltrainer.simulationservice.dto.OralEvent;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * Producteur RabbitMQ de simulation-service (publie simulation.completed sur oral.events).
 */
@Service
public class SimulationProducer {

    private final RabbitTemplate rabbitTemplate;

    public SimulationProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publishSimulationCompleted(Long simulationId, Long userId, double scoreGlobal, String niveauEstime) {
        OralEvent event = OralEvent.of(
                "simulation.completed",
                "simulation-service",
                userId,
                Map.of(
                        "simulationId", simulationId,
                        "scoreGlobal", scoreGlobal,
                        "niveauEstime", niveauEstime != null ? niveauEstime : "B1"
                )
        );
        rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE_ORAL_EVENTS, event.getEventType(), event);
        System.out.println("[RabbitMQ PRODUCER] simulation-service ---> " + event.getEventType() + " (simulationId=" + simulationId + ")");
    }
}
