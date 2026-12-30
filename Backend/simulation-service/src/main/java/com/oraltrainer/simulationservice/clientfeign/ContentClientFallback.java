package com.oraltrainer.simulationservice.clientfeign;

import com.oraltrainer.simulationservice.dto.CertificationDto;
import com.oraltrainer.simulationservice.dto.SujetOralDto;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

/**
 * Réponses de secours lorsque content-service est arrêté ou que son circuit breaker est ouvert :
 * l'examen blanc reste consultable et utilisable, avec un sujet marqué indisponible.
 */
@Component
public class ContentClientFallback implements FallbackFactory<ContentClient> {

    @Override
    public ContentClient create(Throwable cause) {
        FallbackSupport.rethrowBusinessErrors(cause);
        return new ContentClient() {
            @Override
            public SujetOralDto getSubjectById(Long id) {
                FallbackSupport.logDegraded("content-service", cause);
                SujetOralDto dto = new SujetOralDto();
                dto.setId(id);
                dto.setTitre("Sujet n° " + id + " (détail momentanément indisponible)");
                dto.setDureePreparationSec(180);
                dto.setIndisponible(true);
                return dto;
            }

            @Override
            public CertificationDto getCertificationById(Long id) {
                FallbackSupport.logDegraded("content-service", cause);
                CertificationDto dto = new CertificationDto();
                dto.setId(id);
                dto.setLibelle("Certification n° " + id + " (détail momentanément indisponible)");
                dto.setIndisponible(true);
                return dto;
            }
        };
    }
}
