package com.oraltrainer.classroomservice.clientfeign;

import com.oraltrainer.classroomservice.dto.UtilisateurDto;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

/**
 * Réponses de secours lorsque user-service est arrêté ou que son circuit breaker est ouvert.
 */
@Component
public class UserClientFallback implements FallbackFactory<UserClient> {

    @Override
    public UserClient create(Throwable cause) {
        FallbackSupport.rethrowBusinessErrors(cause);
        return id -> {
            FallbackSupport.logDegraded("user-service", cause);
            return UtilisateurDto.indisponible(id);
        };
    }
}
