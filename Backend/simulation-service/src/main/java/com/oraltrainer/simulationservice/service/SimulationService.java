package com.oraltrainer.simulationservice.service;

import com.oraltrainer.simulationservice.clientfeign.ContentClient;
import com.oraltrainer.simulationservice.dto.CertificationDto;
import com.oraltrainer.simulationservice.dto.SimulationDetailDto;
import com.oraltrainer.simulationservice.dto.SujetOralDto;
import com.oraltrainer.simulationservice.entity.*;
import com.oraltrainer.simulationservice.exception.ResourceNotFoundException;
import com.oraltrainer.simulationservice.producer.SimulationProducer;
import com.oraltrainer.simulationservice.repository.EtapeSimulationRepository;
import com.oraltrainer.simulationservice.repository.RelanceExaminateurRepository;
import com.oraltrainer.simulationservice.repository.SimulationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Service métier d'orchestration des examens blancs en 3 étapes, relances et note estimée.
 */
@Service
@Transactional
public class SimulationService {

    private final SimulationRepository simulationRepository;
    private final EtapeSimulationRepository etapeRepository;
    private final RelanceExaminateurRepository relanceRepository;
    private final ContentClient contentClient;
    private final SimulationProducer simulationProducer;

    public SimulationService(
            SimulationRepository simulationRepository,
            EtapeSimulationRepository etapeRepository,
            RelanceExaminateurRepository relanceRepository,
            ContentClient contentClient,
            SimulationProducer simulationProducer
    ) {
        this.simulationRepository = simulationRepository;
        this.etapeRepository = etapeRepository;
        this.relanceRepository = relanceRepository;
        this.contentClient = contentClient;
        this.simulationProducer = simulationProducer;
    }

    @Transactional(readOnly = true)
    public List<Simulation> findAll(Long userId, StatutSimulation statut) {
        if (userId != null && statut != null) {
            return simulationRepository.findByUserIdAndStatut(userId, statut);
        }
        if (userId != null) {
            return simulationRepository.findByUserId(userId);
        }
        if (statut != null) {
            return simulationRepository.findByStatut(statut);
        }
        return simulationRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Simulation findById(Long id) {
        return simulationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Simulation introuvable : id=" + id));
    }

    @Transactional(readOnly = true)
    public SimulationDetailDto getDetails(Long id) {
        Simulation sim = findById(id);
        SujetOralDto sujet = contentClient.getSubjectById(sim.getSubjectId());
        CertificationDto certification = contentClient.getCertificationById(sim.getCertificationId());
        return new SimulationDetailDto(sim, sujet, certification);
    }

    public Simulation create(Simulation simulation) {
        simulation.setStatut(StatutSimulation.CREEE);
        SujetOralDto sujet = contentClient.getSubjectById(simulation.getSubjectId());
        int prepDuration = (sujet != null && sujet.getDureePreparationSec() > 0)
                ? sujet.getDureePreparationSec()
                : 180;
        if (simulation.getEtapes().isEmpty()) {
            simulation.addEtape(buildDefaultStep(TypeEtape.PREPARATION, 1, prepDuration));
            simulation.addEtape(buildDefaultStep(TypeEtape.MONOLOGUE, 2, 300));
            simulation.addEtape(buildDefaultStep(TypeEtape.INTERACTION, 3, 420));
        } else {
            simulation.setEtapes(simulation.getEtapes());
        }
        return simulationRepository.save(simulation);
    }

    public Simulation update(Long id, Simulation updated) {
        Simulation existing = findById(id);
        existing.setUserId(updated.getUserId());
        existing.setCertificationId(updated.getCertificationId());
        existing.setSubjectId(updated.getSubjectId());
        if (updated.getStatut() != null) {
            existing.setStatut(updated.getStatut());
        }
        return simulationRepository.save(existing);
    }

    public void delete(Long id) {
        Simulation existing = findById(id);
        simulationRepository.delete(existing);
    }

    public Simulation start(Long id) {
        Simulation sim = findById(id);
        if (sim.getStatut() != StatutSimulation.CREEE) {
            throw new IllegalStateException("La simulation ne peut être démarrée que depuis l'état CREEE");
        }
        sim.setStatut(StatutSimulation.EN_COURS);
        sim.setDateDebut(LocalDateTime.now());
        sim.getEtapes().stream()
                .min(Comparator.comparingInt(EtapeSimulation::getOrdre))
                .ifPresent(first -> first.setStatut(StatutEtape.EN_COURS));
        return simulationRepository.save(sim);
    }

    public Simulation completeStep(Long simId, Long stepId, Long recordingId) {
        Simulation sim = findById(simId);
        EtapeSimulation current = findStepInSimulation(sim, stepId);
        current.setStatut(StatutEtape.TERMINEE);
        if (recordingId != null) {
            current.setRecordingId(recordingId);
        }

        EtapeSimulation next = sim.getEtapes().stream()
                .filter(e -> e.getOrdre() > current.getOrdre())
                .min(Comparator.comparingInt(EtapeSimulation::getOrdre))
                .orElse(null);

        if (next != null) {
            next.setStatut(StatutEtape.EN_COURS);
        } else {
            sim.setStatut(StatutSimulation.EN_ATTENTE_FEEDBACK);
            sim.setDateFin(LocalDateTime.now());
        }
        return simulationRepository.save(sim);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getStepStatus(Long simId, Long stepId) {
        Simulation sim = findById(simId);
        EtapeSimulation step = findStepInSimulation(sim, stepId);
        boolean recordingAllowed = step.getStatut() == StatutEtape.EN_COURS
                && step.getType() != TypeEtape.PREPARATION;
        return Map.of(
                "simulationId", sim.getId(),
                "simulationStatut", sim.getStatut(),
                "stepId", step.getId(),
                "type", step.getType(),
                "statut", step.getStatut(),
                "recordingAllowed", recordingAllowed
        );
    }

    @Transactional(readOnly = true)
    public List<RelanceExaminateur> getPrompts(Long simId, Long stepId) {
        Simulation sim = findById(simId);
        return findStepInSimulation(sim, stepId).getRelances();
    }

    public RelanceExaminateur addPrompt(Long simId, Long stepId, RelanceExaminateur prompt) {
        Simulation sim = findById(simId);
        EtapeSimulation step = findStepInSimulation(sim, stepId);
        if (step.getType() != TypeEtape.INTERACTION) {
            throw new IllegalArgumentException("Les relances examinateur sont autorisées uniquement pour l'étape INTERACTION");
        }
        if (prompt.getOrdre() <= 0) {
            prompt.setOrdre(step.getRelances().size() + 1);
        }
        if (prompt.getDateEmission() == null) {
            prompt.setDateEmission(LocalDateTime.now());
        }
        step.addRelance(prompt);
        etapeRepository.save(step);
        return prompt;
    }

    public void deletePrompt(Long simId, Long stepId, Long promptId) {
        Simulation sim = findById(simId);
        EtapeSimulation step = findStepInSimulation(sim, stepId);
        RelanceExaminateur target = step.getRelances().stream()
                .filter(r -> r.getId().equals(promptId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Relance introuvable : id=" + promptId));
        step.getRelances().remove(target);
        relanceRepository.delete(target);
    }

    @Transactional(readOnly = true)
    public NoteEstimee getResult(Long id) {
        NoteEstimee note = findById(id).getNoteEstimee();
        if (note == null) {
            throw new ResourceNotFoundException("Aucun résultat calculé pour la simulation id=" + id);
        }
        return note;
    }

    public NoteEstimee upsertResult(Long id, NoteEstimee input) {
        Simulation sim = findById(id);
        NoteEstimee target = sim.getNoteEstimee() != null ? sim.getNoteEstimee() : new NoteEstimee();
        target.setScoreGlobal(input.getScoreGlobal());
        target.setNiveauEstime(input.getNiveauEstime());
        target.setDetailParCritere(input.getDetailParCritere());
        target.setDateCalcul(LocalDateTime.now());
        sim.setNoteEstimee(target);
        sim.setStatut(StatutSimulation.TERMINEE);
        if (sim.getDateFin() == null) {
            sim.setDateFin(LocalDateTime.now());
        }
        Simulation saved = simulationRepository.save(sim);
        String niveau = input.getNiveauEstime() != null ? input.getNiveauEstime().name() : "B1";
        simulationProducer.publishSimulationCompleted(saved.getId(), saved.getUserId(), input.getScoreGlobal(), niveau);
        return saved.getNoteEstimee();
    }

    private EtapeSimulation findStepInSimulation(Simulation sim, Long stepId) {
        return sim.getEtapes().stream()
                .filter(e -> e.getId().equals(stepId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Étape introuvable : stepId=" + stepId + " pour simulationId=" + sim.getId()));
    }

    private EtapeSimulation buildDefaultStep(TypeEtape type, int ordre, int dureeMaxSec) {
        EtapeSimulation step = new EtapeSimulation();
        step.setType(type);
        step.setOrdre(ordre);
        step.setDureeMaxSec(dureeMaxSec);
        step.setStatut(StatutEtape.EN_ATTENTE);
        return step;
    }
}
