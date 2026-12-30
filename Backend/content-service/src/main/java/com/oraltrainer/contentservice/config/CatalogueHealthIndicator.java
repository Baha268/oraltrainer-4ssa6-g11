package com.oraltrainer.contentservice.config;

import com.oraltrainer.contentservice.repository.ExerciceRepository;
import com.oraltrainer.contentservice.repository.SujetOralRepository;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

/**
 * Indicateur personnalisé « catalogue » de /actuator/health : vérifie que le catalogue est lisible.
 */
@Component("catalogue")
public class CatalogueHealthIndicator implements HealthIndicator {

    private final SujetOralRepository sujetRepository;
    private final ExerciceRepository exerciceRepository;

    public CatalogueHealthIndicator(SujetOralRepository sujetRepository, ExerciceRepository exerciceRepository) {
        this.sujetRepository = sujetRepository;
        this.exerciceRepository = exerciceRepository;
    }

    @Override
    public Health health() {
        try {
            return Health.up()
                    .withDetail("sujets", sujetRepository.count())
                    .withDetail("exercices", exerciceRepository.count())
                    .build();
        } catch (RuntimeException ex) {
            return Health.down().withDetail("raison", "Catalogue illisible").build();
        }
    }
}
