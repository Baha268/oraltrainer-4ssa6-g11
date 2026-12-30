package com.oraltrainer.classroomservice.clientfeign;

import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

/**
 * progress-service arrêté ou circuit ouvert : l'absence de réponse est signalée, une liste vide
 * voudrait dire « aucun résultat ». Le tableau de bord s'affiche alors sans moyenne.
 */
@Component
public class ProgressClientFallback implements FallbackFactory<ProgressClient> {

    @Override
    public ProgressClient create(Throwable cause) {
        FallbackSupport.rethrowBusinessErrors(cause);
        return userIds -> {
            throw FallbackSupport.unavailable("progress-service", cause);
        };
    }
}
