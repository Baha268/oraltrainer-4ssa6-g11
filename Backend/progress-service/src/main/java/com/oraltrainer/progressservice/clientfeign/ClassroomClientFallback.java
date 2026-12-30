package com.oraltrainer.progressservice.clientfeign;

import java.util.List;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

/**
 * Réponses de secours lorsque classroom-service est arrêté ou que son circuit breaker est ouvert.
 */
@Component
public class ClassroomClientFallback implements FallbackFactory<ClassroomClient> {

    @Override
    public ClassroomClient create(Throwable cause) {
        FallbackSupport.rethrowBusinessErrors(cause);
        // L'alerte est créée sans formateur plutôt que perdue
        return userId -> {
            FallbackSupport.logDegraded("classroom-service", cause);
            return List.of();
        };
    }
}
