package com.oraltrainer.progressservice.service;

import com.oraltrainer.progressservice.clientfeign.ClassroomClient;
import com.oraltrainer.progressservice.clientfeign.ContentClient;
import com.oraltrainer.progressservice.dto.ClasseDto;
import com.oraltrainer.progressservice.dto.ExerciceDto;
import com.oraltrainer.progressservice.dto.RecommendationDto;
import com.oraltrainer.progressservice.entity.*;
import com.oraltrainer.progressservice.exception.ResourceNotFoundException;
import com.oraltrainer.progressservice.producer.ProgressProducer;
import com.oraltrainer.progressservice.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Service métier de suivi de progression, objectifs, alertes, attestations et recommandations.
 */
@Service
@Transactional
public class ProgressService {

    private final ProgressionRepository progressionRepository;
    private final HistoriqueScoreRepository historiqueRepository;
    private final ObjectifRepository objectifRepository;
    private final AlerteProgressionRepository alerteRepository;
    private final AttestationRepository attestationRepository;
    private final ContentClient contentClient;
    private final ClassroomClient classroomClient;
    private final ProgressProducer progressProducer;

    public ProgressService(
            ProgressionRepository progressionRepository,
            HistoriqueScoreRepository historiqueRepository,
            ObjectifRepository objectifRepository,
            AlerteProgressionRepository alerteRepository,
            AttestationRepository attestationRepository,
            ContentClient contentClient,
            ClassroomClient classroomClient,
            ProgressProducer progressProducer
    ) {
        this.progressionRepository = progressionRepository;
        this.historiqueRepository = historiqueRepository;
        this.objectifRepository = objectifRepository;
        this.alerteRepository = alerteRepository;
        this.attestationRepository = attestationRepository;
        this.contentClient = contentClient;
        this.classroomClient = classroomClient;
        this.progressProducer = progressProducer;
    }

    // --- Progression ---

    @Transactional(readOnly = true)
    public List<Progression> findAllProgressions() {
        return progressionRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Progression findByUserId(Long userId) {
        return progressionRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Progression introuvable pour userId=" + userId));
    }

    public Progression createProgression(Progression progression) {
        if (progressionRepository.existsByUserId(progression.getUserId())) {
            throw new IllegalStateException("Une progression existe déjà pour userId=" + progression.getUserId());
        }
        progression.setHistoriques(progression.getHistoriques());
        progression.setObjectifs(progression.getObjectifs());
        progression.setAlertes(progression.getAlertes());
        progression.setAttestations(progression.getAttestations());
        return progressionRepository.save(progression);
    }

    public Progression updateProgression(Long userId, Progression updated) {
        Progression existing = findByUserId(userId);
        if (updated.getNiveauActuel() != null) {
            existing.setNiveauActuel(updated.getNiveauActuel());
        }
        if (updated.getTendance() != null) {
            existing.setTendance(updated.getTendance());
        }
        existing.setDateMaj(LocalDateTime.now());
        if (updated.getDerniereActivite() != null) {
            existing.setDerniereActivite(updated.getDerniereActivite());
        }
        return progressionRepository.save(existing);
    }

    public void deleteProgression(Long userId) {
        Progression existing = findByUserId(userId);
        progressionRepository.delete(existing);
    }

    @Transactional(readOnly = true)
    public List<HistoriqueScore> getHistory(Long userId) {
        return findByUserId(userId).getHistoriques();
    }

    public HistoriqueScore addHistory(Long userId, HistoriqueScore entry) {
        if (entry.getSourceEventId() != null && historiqueRepository.existsBySourceEventId(entry.getSourceEventId())) {
            throw new IllegalStateException("Événement déjà comptabilisé : sourceEventId=" + entry.getSourceEventId());
        }
        if (entry.getSourceEventId() == null || entry.getSourceEventId().isBlank()) {
            entry.setSourceEventId("evt-" + UUID.randomUUID());
        }
        if (entry.getDateMesure() == null) {
            entry.setDateMesure(LocalDateTime.now());
        }
        Progression prog = findOrCreateProgression(userId);
        prog.addHistorique(entry);
        prog.setDerniereActivite(LocalDateTime.now());
        prog.setDateMaj(LocalDateTime.now());
        progressionRepository.save(prog);
        return entry;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getTrend(Long userId) {
        Progression prog = findByUserId(userId);
        double moyenne = prog.getHistoriques().stream()
                .mapToDouble(HistoriqueScore::getScore)
                .average()
                .orElse(0.0);
        return Map.of(
                "userId", userId,
                "niveauActuel", prog.getNiveauActuel(),
                "tendance", prog.getTendance(),
                "moyenneScores", Math.round(moyenne * 100.0) / 100.0,
                "nombreMesures", prog.getHistoriques().size()
        );
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getSummary(List<Long> userIds) {
        List<Progression> targets = (userIds == null || userIds.isEmpty())
                ? progressionRepository.findAll()
                : progressionRepository.findByUserIdIn(userIds);
        return targets.stream()
                .map(p -> Map.<String, Object>of(
                        "userId", p.getUserId(),
                        "niveauActuel", p.getNiveauActuel(),
                        "tendance", p.getTendance(),
                        "moyenneScores", p.getHistoriques().stream().mapToDouble(HistoriqueScore::getScore).average().orElse(0.0),
                        "nbAttestations", p.getAttestations().size(),
                        "nbAlertesOuvertes", p.getAlertes().stream().filter(a -> !a.isTraitee()).count()
                ))
                .toList();
    }

    // --- Objectifs ---

    @Transactional(readOnly = true)
    public List<Objectif> findGoals(Long userId) {
        return userId != null ? objectifRepository.findByProgressionUserId(userId) : objectifRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Objectif findGoalById(Long id) {
        return objectifRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Objectif introuvable : id=" + id));
    }

    public Objectif createGoal(Long userIdParam, Objectif goal) {
        Long uid = userIdParam != null ? userIdParam : (goal.getUserId() != null ? goal.getUserId() : 1L);
        Progression prog = findOrCreateProgression(uid);
        goal.setProgression(prog);
        return objectifRepository.save(goal);
    }

    public Objectif updateGoal(Long id, Objectif updated) {
        Objectif existing = findGoalById(id);
        existing.setNiveauCible(updated.getNiveauCible());
        existing.setCompetence(updated.getCompetence());
        existing.setEcheance(updated.getEcheance());
        existing.setPourcentageAtteint(updated.getPourcentageAtteint());
        if (updated.getStatut() != null) {
            existing.setStatut(updated.getStatut());
        }
        return objectifRepository.save(existing);
    }

    public void deleteGoal(Long id) {
        Objectif existing = findGoalById(id);
        if (existing.getProgression() != null) {
            existing.getProgression().getObjectifs().remove(existing);
        }
        objectifRepository.delete(existing);
    }

    // --- Alertes ---

    @Transactional(readOnly = true)
    public List<AlerteProgression> findAlerts(Long userId, Long formateurId, Boolean traitee) {
        return alerteRepository.findAll().stream()
                .filter(a -> userId == null || (a.getUserId() != null && a.getUserId().equals(userId)))
                .filter(a -> formateurId == null || formateurId.equals(a.getFormateurId()))
                .filter(a -> traitee == null || a.isTraitee() == traitee)
                .toList();
    }

    @Transactional(readOnly = true)
    public AlerteProgression findAlertById(Long id) {
        return alerteRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Alerte introuvable : id=" + id));
    }

    public AlerteProgression createAlert(Long userIdParam, AlerteProgression alerte) {
        Long uid = userIdParam != null ? userIdParam : (alerte.getUserId() != null ? alerte.getUserId() : 1L);
        if (alerte.getFormateurId() == null) {
            List<ClasseDto> classes = classroomClient.getClassesByLearner(uid);
            if (classes != null && !classes.isEmpty()) {
                alerte.setFormateurId(classes.get(0).getFormateurId());
            }
        }
        Progression prog = findOrCreateProgression(uid);
        alerte.setProgression(prog);
        if (alerte.getDateCreation() == null) {
            alerte.setDateCreation(LocalDateTime.now());
        }
        AlerteProgression saved = alerteRepository.save(alerte);
        progressProducer.publishAlertRaised(
                saved.getId(),
                uid,
                saved.getFormateurId(),
                saved.getType() != null ? saved.getType().name() : "ALERTE",
                saved.getMessage()
        );
        return saved;
    }

    public AlerteProgression updateAlert(Long id, AlerteProgression updated) {
        AlerteProgression existing = findAlertById(id);
        existing.setType(updated.getType());
        existing.setMessage(updated.getMessage());
        existing.setFormateurId(updated.getFormateurId());
        existing.setTraitee(updated.isTraitee());
        return alerteRepository.save(existing);
    }

    public AlerteProgression resolveAlert(Long id) {
        AlerteProgression existing = findAlertById(id);
        existing.setTraitee(true);
        return alerteRepository.save(existing);
    }

    public void deleteAlert(Long id) {
        AlerteProgression existing = findAlertById(id);
        if (existing.getProgression() != null) {
            existing.getProgression().getAlertes().remove(existing);
        }
        alerteRepository.delete(existing);
    }

    // --- Attestations ---

    @Transactional(readOnly = true)
    public List<Attestation> findAttestations(Long userId) {
        return userId != null ? attestationRepository.findByProgressionUserId(userId) : attestationRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Attestation findAttestationById(Long id) {
        return attestationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Attestation introuvable : id=" + id));
    }

    @Transactional(readOnly = true)
    public Attestation verifyAttestation(String code) {
        return attestationRepository.findByCodeVerification(code)
                .orElseThrow(() -> new ResourceNotFoundException("Attestation introuvable pour le code : " + code));
    }

    public Attestation createAttestation(Long userIdParam, Attestation attestation) {
        contentClient.getCertificationById(attestation.getCertificationId());
        Long uid = userIdParam != null ? userIdParam : (attestation.getUserId() != null ? attestation.getUserId() : 1L);
        Progression prog = findOrCreateProgression(uid);
        attestation.setProgression(prog);
        if (attestation.getCodeVerification() == null || attestation.getCodeVerification().isBlank()) {
            attestation.setCodeVerification("ORAL-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        }
        if (attestation.getDateEmission() == null) {
            attestation.setDateEmission(LocalDateTime.now());
        }
        Attestation saved = attestationRepository.save(attestation);
        progressProducer.publishAttestationIssued(
                saved.getId(),
                uid,
                saved.getCertificationId(),
                saved.getNiveau() != null ? saved.getNiveau().name() : "B1",
                saved.getCodeVerification()
        );
        return saved;
    }

    public void deleteAttestation(Long id) {
        Attestation existing = findAttestationById(id);
        if (existing.getProgression() != null) {
            existing.getProgression().getAttestations().remove(existing);
        }
        attestationRepository.delete(existing);
    }

    // --- Recommandations dynamiques ---

    @Transactional(readOnly = true)
    public List<RecommendationDto> getRecommendations(Long userId) {
        Progression prog = findByUserId(userId);
        return prog.getHistoriques().stream()
                .sorted(Comparator.comparingDouble(HistoriqueScore::getScore))
                .limit(3)
                .map(h -> {
                    String tag = h.getCompetence().name().toLowerCase();
                    String niveau = h.getNiveau().name();
                    List<ExerciceDto> exercices = contentClient.getExercises(List.of(tag), niveau);
                    return new RecommendationDto(
                            h.getCompetence().name(),
                            h.getScore(),
                            tag,
                            niveau,
                            exercices
                    );
                })
                .toList();
    }

    private Progression findOrCreateProgression(Long userId) {
        return progressionRepository.findByUserId(userId)
                .orElseGet(() -> {
                    Progression created = new Progression();
                    created.setUserId(userId);
                    return progressionRepository.save(created);
                });
    }
}
