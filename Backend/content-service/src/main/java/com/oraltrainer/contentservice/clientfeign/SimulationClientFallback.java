package com.oraltrainer.contentservice.clientfeign;

import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

/**
 * Réponse de secours lorsque simulation-service est arrêté ou que son circuit breaker est ouvert.
 */
@Component
public class SimulationClientFallback implements FallbackFactory<SimulationClient> {

    @Override
    public SimulationClient create(Throwable cause) {
        FallbackSupport.rethrowBusinessErrors(cause);
        // Une suppression ne s'annule pas : sans réponse, on refuse plutôt que de casser un examen
        return subjectId -> {
            throw FallbackSupport.unavailable("simulation-service", cause);
        };
    }
}
