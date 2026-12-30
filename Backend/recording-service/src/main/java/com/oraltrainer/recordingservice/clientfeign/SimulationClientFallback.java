package com.oraltrainer.recordingservice.clientfeign;

import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

/**
 * Réponses de secours lorsque simulation-service est arrêté ou que son circuit breaker est ouvert.
 */
@Component
public class SimulationClientFallback implements FallbackFactory<SimulationClient> {

    @Override
    public SimulationClient create(Throwable cause) {
        FallbackSupport.rethrowBusinessErrors(cause);
        // L'état de l'étape doit être vérifié avant d'accepter un enregistrement d'examen
        return (simulationId, stepId) -> {
            throw FallbackSupport.unavailable("simulation-service", cause);
        };
    }
}
