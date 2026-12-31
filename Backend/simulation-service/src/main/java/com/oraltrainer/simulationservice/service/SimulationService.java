package com.oraltrainer.simulationservice.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.oraltrainer.simulationservice.dto.SimulationUpdateRequest;
import com.oraltrainer.simulationservice.clientfeign.ContentClient;
import com.oraltrainer.simulationservice.dto.CertificationDto;
import com.oraltrainer.simulationservice.dto.SimulationDetailDto;
import com.oraltrainer.simulationservice.dto.SujetOralDto;
import com.oraltrainer.simulationservice.dto.UtilisationSujetDto;
import com.oraltrainer.simulationservice.entity.*;
import com.oraltrainer.simulationservice.exception.ResourceNotFoundException;
import com.oraltrainer.simulationservice.producer.SimulationProducer;
import com.oraltrainer.simulationservice.repository.RelanceExaminateurRepository;
import com.oraltrainer.simulationservice.repository.SimulationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Service métier d'orchestration des examens blancs en 3 étapes, relances et note estimée.
 */
@Service
@Transactional
public class SimulationService {

    private final SimulationRepository simulationRepository;
    private final RelanceExaminateurRepository relanceRepository;
    private final ContentClient contentClient;
    private final SimulationProducer simulationProducer;
    private final RelanceGenerator relanceGenerator;
    private final ObjectMapper objectMapper;

    public SimulationService(
            SimulationRepository simulationRepository,
            RelanceExaminateurRepository relanceRepository,
            ContentClient contentClient,
            SimulationProducer simulationProducer,
            RelanceGenerator relanceGenerator,
            ObjectMapper objectMapper
    ) {
        this.simulationRepository = simulationRepository;
        this.relanceRepository = relanceRepository;
        this.contentClient = contentClient;
        this.simulationProducer = simulationProducer;
        this.relanceGenerator = relanceGenerator;
        this.objectMapper = objectMapper;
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
    public UtilisationSujetDto getSubjectUsage(Long subjectId) {
        return new UtilisationSujetDto(subjectId, simulationRepository.countBySubjectId(subjectId));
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
        simulation.setDateDebut(null);
        simulation.setDateFin(null);
        simulation.setNoteEstimee(null);
        SujetOralDto sujet = contentClient.getSubjectById(simulation.getSubjectId());
        int prepDuration = (sujet != null && sujet.getDureePreparationSec() > 0)
                ? sujet.getDureePreparationSec()
                : 180;
        if (simulation.getEtapes().isEmpty()) {
            simulation.addEtape(buildDefaultStep(TypeEtape.PREPARATION, 1, prepDuration));
            simulation.addEtape(buildDefaultStep(TypeEtape.MONOLOGUE, 2, 300));
            simulation.addEtape(buildDefaultStep(TypeEtape.INTERACTION, 3, 420));
        } else {
            simulation.getEtapes().forEach(etape -> etape.setStatut(StatutEtape.EN_ATTENTE));
        }
        return simulationRepository.save(simulation);
    }

    public Simulation update(Long id, SimulationUpdateRequest updated) {
        Simulation existing = findById(id);
        existing.setUserId(updated.userId());
        existing.setCertificationId(updated.certificationId());
        existing.setSubjectId(updated.subjectId());
        if (updated.statut() != null) {
            existing.setStatut(updated.statut());
        }
        return simulationRepository.save(existing);
    }

    public void delete(Long id) {
        Simulation existing = findById(id);
        simulationRepository.delete(existing);
    }

    public Simulation start(Long id) {
        Simulation sim = findForUpdate(id);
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
        Simulation sim = findForUpdate(simId);
        EtapeSimulation current = findStepInSimulation(sim, stepId);
        if (sim.getStatut() != StatutSimulation.EN_COURS || current.getStatut() != StatutEtape.EN_COURS) {
            throw new IllegalStateException("Seule l'étape en cours d'une simulation démarrée peut être terminée (simulation : "
                    + sim.getStatut() + ", étape : " + current.getStatut() + ")");
        }
        if (current.getType() != TypeEtape.PREPARATION && recordingId == null) {
            throw new IllegalArgumentException("L'étape " + current.getType() + " se termine avec son enregistrement : paramètre recordingId obligatoire");
        }
        current.setStatut(StatutEtape.TERMINEE);
        current.setRecordingId(recordingId);

        EtapeSimulation next = sim.getEtapes().stream()
                .filter(e -> e.getOrdre() > current.getOrdre())
                .min(Comparator.comparingInt(EtapeSimulation::getOrdre))
                .orElse(null);

        if (next != null) {
            next.setStatut(StatutEtape.EN_COURS);
            if (next.getType() == TypeEtape.INTERACTION && next.getRelances().isEmpty()) {
                relanceGenerator.generer(contentClient.getSubjectById(sim.getSubjectId())).forEach(next::addRelance);
            }
        } else {
            sim.setStatut(StatutSimulation.EN_ATTENTE_FEEDBACK);
            sim.setDateFin(LocalDateTime.now());
            finalizeIfComplete(sim);
        }
        return simulationRepository.save(sim);
    }

    /**
     * Message feedback.generated : la note est gardée sur l'étape même si l'examen est encore en cours.
     * Le résultat final est calculé quand toutes les étapes orales sont notées, quel que soit l'ordre d'arrivée.
     */
    public void applyFeedback(Long simId, Long etapeId, Long recordingId, double score) {
        Simulation sim = findForUpdate(simId);
        Optional<EtapeSimulation> step = sim.getEtapes().stream()
                .filter(e -> etapeId != null ? e.getId().equals(etapeId) : recordingId != null && recordingId.equals(e.getRecordingId()))
                .findFirst();
        if (step.isEmpty() || sim.getStatut() == StatutSimulation.TERMINEE) {
            return;
        }
        step.get().setScoreFeedback(score);
        finalizeIfComplete(sim);
        simulationRepository.save(sim);
    }

    private void finalizeIfComplete(Simulation sim) {
        List<EtapeSimulation> oral = sim.getEtapes().stream().filter(e -> e.getType() != TypeEtape.PREPARATION).toList();
        boolean allScored = !oral.isEmpty() && oral.stream().allMatch(e -> e.getScoreFeedback() != null);
        if (sim.getStatut() != StatutSimulation.EN_ATTENTE_FEEDBACK || !allScored) {
            return;
        }
        double average = oral.stream().mapToDouble(EtapeSimulation::getScoreFeedback).average().orElse(0);
        double score = Math.round(average * 10.0) / 10.0;
        NoteEstimee note = sim.getNoteEstimee() != null ? sim.getNoteEstimee() : new NoteEstimee();
        note.setScoreGlobal(score);
        note.setNiveauEstime(BaremeCecrl.niveau(score));
        note.setDetailParCritere(detailByStep(oral));
        note.setDateCalcul(LocalDateTime.now());
        sim.setNoteEstimee(note);
        sim.setStatut(StatutSimulation.TERMINEE);
        simulationProducer.publishSimulationCompleted(sim.getId(), sim.getUserId(), score, note.getNiveauEstime().name());
    }

    private String detailByStep(List<EtapeSimulation> steps) {
        Map<String, Double> detail = new LinkedHashMap<>();
        steps.forEach(step -> detail.put(step.getType().name(), step.getScoreFeedback()));
        try {
            return objectMapper.writeValueAsString(detail);
        } catch (JsonProcessingException ex) {
            throw new IllegalArgumentException("Détail de note illisible", ex);
        }
    }

    private Simulation findForUpdate(Long id) {
        return simulationRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Simulation introuvable : id=" + id));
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
        return relanceRepository.save(prompt);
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
        simulationProducer.publishSimulationCompleted(saved.getId(), saved.getUserId(), input.getScoreGlobal(), input.getNiveauEstime().name());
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
