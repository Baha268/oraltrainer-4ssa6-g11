package com.oraltrainer.simulationservice.clientfeign;

import com.oraltrainer.simulationservice.exception.ResourceNotFoundException;
import com.oraltrainer.simulationservice.exception.ServiceIndisponibleException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;

/**
 * Règle commune des fallbacks : une erreur métier (404, 400, 409, 403) n'est pas une panne et remonte telle quelle.
 */
final class FallbackSupport {

    private static final Logger log = LoggerFactory.getLogger(FallbackSupport.class);

    private FallbackSupport() {}

    static void rethrowBusinessErrors(Throwable cause) {
        if (cause instanceof ResourceNotFoundException
                || cause instanceof IllegalArgumentException
                || cause instanceof IllegalStateException
                || cause instanceof AccessDeniedException) {
            throw (RuntimeException) cause;
        }
    }

    static void logDegraded(String service, Throwable cause) {
        log.warn("[FALLBACK] {} indisponible, réponse dégradée utilisée : {}", service, cause.toString());
    }

    static ServiceIndisponibleException unavailable(String service, Throwable cause) {
        log.warn("[FALLBACK] {} indisponible : {}", service, cause.toString());
        return new ServiceIndisponibleException(service + " ne répond pas pour le moment, réessayez dans quelques instants.", cause);
    }
}
