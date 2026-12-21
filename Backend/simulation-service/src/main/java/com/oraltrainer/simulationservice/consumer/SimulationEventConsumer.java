package com.oraltrainer.simulationservice.consumer;

import com.oraltrainer.simulationservice.config.RabbitMQConfig;
import com.oraltrainer.simulationservice.dto.OralEvent;
import com.oraltrainer.simulationservice.entity.NiveauCECRL;
import com.oraltrainer.simulationservice.entity.NoteEstimee;
import com.oraltrainer.simulationservice.entity.Simulation;
import com.oraltrainer.simulationservice.entity.StatutSimulation;
import com.oraltrainer.simulationservice.repository.SimulationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Consumer RabbitMQ de simulation-service : écoute feedback.generated et finalise les simulations en attente.
 */
@Component
public class SimulationEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(SimulationEventConsumer.class);

    private final SimulationRepository simulationRepository;

    public SimulationEventConsumer(SimulationRepository simulationRepository) {
        this.simulationRepository = simulationRepository;
    }

    @RabbitListener(queues = RabbitMQConfig.QUEUE_SIMULATION_FEEDBACK)
    @Transactional
    public void onFeedbackGenerated(OralEvent event) {
        if (event == null || event.getPayload() == null) {
            return;
        }
        Map<String, Object> payload = event.getPayload();
        Long simulationId = toLong(payload.get("simulationId"));
        if (simulationId == null) {
            log.info("---> [RabbitMQ CONSUMER] simulation-service: feedback.generated reçu sans simulationId (eventId={})",
                    event.getEventId());
            return;
        }

        simulationRepository.findById(simulationId).ifPresentOrElse(sim -> {
            if (sim.getStatut() == StatutSimulation.TERMINEE) {
                log.info("---> [RabbitMQ CONSUMER] simulation-service: simulation id={} déjà TERMINEE (idempotent)", simulationId);
                return;
            }
            if (sim.getStatut() == StatutSimulation.EN_ATTENTE_FEEDBACK) {
                double score = payload.get("scoreGlobal") instanceof Number num ? num.doubleValue() : 75.0;
                NiveauCECRL niveau = NiveauCECRL.B1;
                if (payload.get("niveauEstime") != null) {
                    try {
                        niveau = NiveauCECRL.valueOf(payload.get("niveauEstime").toString());
                    } catch (IllegalArgumentException ignored) {
                        niveau = NiveauCECRL.B1;
                    }
                }
                NoteEstimee note = sim.getNoteEstimee() != null ? sim.getNoteEstimee() : new NoteEstimee();
                note.setScoreGlobal(score);
                note.setNiveauEstime(niveau);
                note.setDateCalcul(LocalDateTime.now());
                sim.setNoteEstimee(note);
                sim.setStatut(StatutSimulation.TERMINEE);
                if (sim.getDateFin() == null) {
                    sim.setDateFin(LocalDateTime.now());
                }
                simulationRepository.save(sim);
                log.info("---> [RabbitMQ CONSUMER] simulation-service: simulation id={} finalisée suite à feedback.generated (score={}, niveau={})",
                        simulationId, score, niveau);
            }
        }, () -> log.warn("---> [RabbitMQ CONSUMER] simulation-service: simulation introuvable id={}", simulationId));
    }

    private Long toLong(Object val) {
        if (val instanceof Number num) {
            return num.longValue();
        }
        if (val != null) {
            try {
                return Long.parseLong(val.toString());
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }
}
