package com.oraltrainer.simulationservice.producer;

import com.oraltrainer.simulationservice.dto.OralEvent;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * Événement de simulation-service : simulation.completed.
 */
@Service
public class SimulationProducer {

    private final OralEventPublisher publisher;

    public SimulationProducer(OralEventPublisher publisher) {
        this.publisher = publisher;
    }

    public void publishSimulationCompleted(Long simulationId, Long userId, double scoreGlobal, String niveauEstime) {
        publisher.publish(OralEvent.of("simulation.completed", "simulation-service", userId,
                Map.of("simulationId", simulationId, "scoreGlobal", scoreGlobal, "niveauEstime", niveauEstime)));
    }
}
