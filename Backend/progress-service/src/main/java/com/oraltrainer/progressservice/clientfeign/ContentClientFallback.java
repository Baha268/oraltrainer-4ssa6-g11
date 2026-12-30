package com.oraltrainer.progressservice.clientfeign;

import com.oraltrainer.progressservice.dto.CertificationDto;
import com.oraltrainer.progressservice.dto.ExerciceDto;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Réponses de secours lorsque content-service est arrêté ou que son circuit breaker est ouvert.
 */
@Component
public class ContentClientFallback implements FallbackFactory<ContentClient> {

    @Override
    public ContentClient create(Throwable cause) {
        FallbackSupport.rethrowBusinessErrors(cause);
        return new ContentClient() {
            /** Une attestation ne se délivre pas sans vérifier la certification. */
            @Override
            public CertificationDto getCertificationById(Long id) {
                throw FallbackSupport.unavailable("content-service", cause);
            }

            @Override
            public List<ExerciceDto> getExercises(List<String> tags, String niveau) {
                FallbackSupport.logDegraded("content-service", cause);
                return List.of();
            }
        };
    }
}
