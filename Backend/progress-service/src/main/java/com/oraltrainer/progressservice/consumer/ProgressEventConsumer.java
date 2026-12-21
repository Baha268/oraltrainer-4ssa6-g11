package com.oraltrainer.progressservice.consumer;

import com.oraltrainer.progressservice.config.RabbitMQConfig;
import com.oraltrainer.progressservice.dto.OralEvent;
import com.oraltrainer.progressservice.entity.*;
import com.oraltrainer.progressservice.repository.HistoriqueScoreRepository;
import com.oraltrainer.progressservice.repository.ProgressionRepository;
import com.oraltrainer.progressservice.service.ProgressService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Consumer RabbitMQ de progress-service : met à jour l'historique et la progression de manière idempotente.
 */
@Component
public class ProgressEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(ProgressEventConsumer.class);

    private final ProgressService progressService;
    private final HistoriqueScoreRepository historiqueRepository;
    private final ProgressionRepository progressionRepository;

    public ProgressEventConsumer(
            ProgressService progressService,
            HistoriqueScoreRepository historiqueRepository,
            ProgressionRepository progressionRepository
    ) {
        this.progressService = progressService;
        this.historiqueRepository = historiqueRepository;
        this.progressionRepository = progressionRepository;
    }

    @RabbitListener(queues = RabbitMQConfig.QUEUE_PROGRESS_EVENTS)
    @Transactional
    public void onOralEvent(OralEvent event) {
        if (event == null || event.getEventType() == null) {
            return;
        }
        Long userId = event.getUserId() != null ? event.getUserId() : 1L;
        String eventId = event.getEventId();
        Map<String, Object> payload = event.getPayload() != null ? event.getPayload() : Map.of();

        switch (event.getEventType()) {
            case "feedback.generated", "simulation.completed" -> {
                if (eventId != null && historiqueRepository.existsBySourceEventId(eventId)) {
                    log.info("---> [RabbitMQ CONSUMER] progress-service: événement déjà traité (idempotent) eventId={}", eventId);
                    return;
                }
                double score = payload.get("scoreGlobal") instanceof Number num ? num.doubleValue() : 70.0;
                NiveauCECRL niveau = parseNiveau(payload.get("niveauEstime"));
                SourceScore source = "simulation.completed".equals(event.getEventType())
                        ? SourceScore.SIMULATION
                        : SourceScore.EXERCICE;

                HistoriqueScore entry = new HistoriqueScore();
                entry.setCompetence(Competence.FLUIDITE);
                entry.setScore(score);
                entry.setNiveau(niveau);
                entry.setSource(source);
                entry.setSourceEventId(eventId);
                entry.setDateMesure(LocalDateTime.now());
                progressService.addHistory(userId, entry);

                log.info("---> [RabbitMQ CONSUMER] progress-service: {} traité pour userId={} (score={}, niveau={}, eventId={})",
                        event.getEventType(), userId, score, niveau, eventId);
            }
            case "feedback.validated" -> {
                progressionRepository.findByUserId(userId).ifPresent(prog -> {
                    prog.setDateMaj(LocalDateTime.now());
                    progressionRepository.save(prog);
                });
                log.info("---> [RabbitMQ CONSUMER] progress-service: feedback.validated reçu pour userId={} (eventId={})",
                        userId, eventId);
            }
            default -> log.info("---> [RabbitMQ CONSUMER] progress-service: événement ignoré {} (eventId={})",
                    event.getEventType(), eventId);
        }
    }

    private NiveauCECRL parseNiveau(Object val) {
        if (val != null) {
            try {
                return NiveauCECRL.valueOf(val.toString());
            } catch (IllegalArgumentException ignored) {
                return NiveauCECRL.B1;
            }
        }
        return NiveauCECRL.B1;
    }
}
