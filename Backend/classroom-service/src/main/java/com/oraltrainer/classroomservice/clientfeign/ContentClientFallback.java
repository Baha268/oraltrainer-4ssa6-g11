package com.oraltrainer.classroomservice.clientfeign;

import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

/**
 * Réponses de secours lorsque content-service est arrêté ou que son circuit breaker est ouvert.
 */
@Component
public class ContentClientFallback implements FallbackFactory<ContentClient> {

    @Override
    public ContentClient create(Throwable cause) {
        FallbackSupport.rethrowBusinessErrors(cause);
        // Vérification obligatoire avant d'assigner un parcours : pas de valeur de secours possible
        return id -> {
            throw FallbackSupport.unavailable("content-service", cause);
        };
    }
}
