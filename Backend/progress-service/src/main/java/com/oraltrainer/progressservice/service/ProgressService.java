package com.oraltrainer.progressservice.service;

import com.oraltrainer.progressservice.dto.AlerteUpdateRequest;
import com.oraltrainer.progressservice.dto.CertificationDto;
import com.oraltrainer.progressservice.dto.ObjectifUpdateRequest;
import com.oraltrainer.progressservice.dto.ProgressionUpdateRequest;
import com.oraltrainer.progressservice.clientfeign.ClassroomClient;
import com.oraltrainer.progressservice.clientfeign.ContentClient;
import com.oraltrainer.progressservice.dto.ClasseDto;
import com.oraltrainer.progressservice.dto.ExerciceDto;
import com.oraltrainer.progressservice.dto.RecommendationDto;
import com.oraltrainer.progressservice.entity.*;
import com.oraltrainer.progressservice.exception.ResourceNotFoundException;
import com.oraltrainer.progressservice.producer.ProgressProducer;
import com.oraltrainer.progressservice.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Service métier de suivi de progression, objectifs, alertes, attestations et recommandations.
 */
@Service
@Transactional
public class ProgressService {

    /** Baisse (en points sur 20) qui déclenche une alerte au formateur, distribuée par le Config Server. */
    @Value("${oraltrain.progress.seuil-baisse:2.0}")
    private double seuilBaisse;

    private final ProgressionRepository progressionRepository;
    private final HistoriqueScoreRepository historiqueRepository;
    private final ObjectifRepository objectifRepository;
    private final AlerteProgressionRepository alerteRepository;
    private final AttestationRepository attestationRepository;
    private final ContentClient contentClient;
    private final ClassroomClient classroomClient;
    private final ProgressProducer progressProducer;
    private final ProgressCalculator progressCalculator;

    public ProgressService(
            ProgressionRepository progressionRepository,
            HistoriqueScoreRepository historiqueRepository,
            ObjectifRepository objectifRepository,
            AlerteProgressionRepository alerteRepository,
            AttestationRepository attestationRepository,
            ContentClient contentClient,
            ClassroomClient classroomClient,
            ProgressProducer progressProducer,
            ProgressCalculator progressCalculator
    ) {
        this.progressionRepository = progressionRepository;
        this.historiqueRepository = historiqueRepository;
        this.objectifRepository = objectifRepository;
        this.alerteRepository = alerteRepository;
        this.attestationRepository = attestationRepository;
        this.contentClient = contentClient;
        this.classroomClient = classroomClient;
        this.progressProducer = progressProducer;
        this.progressCalculator = progressCalculator;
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
        return progressionRepository.save(progression);
    }

    public Progression updateProgression(Long userId, ProgressionUpdateRequest updated) {
        Progression existing = findByUserId(userId);
        if (updated.niveauActuel() != null) {
            existing.setNiveauActuel(updated.niveauActuel());
        }
        if (updated.tendance() != null) {
            existing.setTendance(updated.tendance());
        }
        existing.setDateMaj(LocalDateTime.now());
        if (updated.derniereActivite() != null) {
            existing.setDerniereActivite(updated.derniereActivite());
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
        progressCalculator.recalculer(prog);
        return historiqueRepository.save(entry);
    }

    /**
     * feedback.generated : une mesure par critère, puis recalcul du niveau, de la tendance et des objectifs.
     * Renvoie false si ce feedback a déjà été compté (message livré deux fois).
     */
    public boolean recordFeedback(Long userId, Long feedbackId, String eventId, SourceScore source, Map<Competence, Double> scores) {
        if (feedbackId != null && historiqueRepository.existsByFeedbackId(feedbackId)) {
            return false;
        }
        Progression prog = findOrCreateProgression(userId);
        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.MILLIS);
        scores.forEach((competence, score) -> {
            HistoriqueScore entry = new HistoriqueScore();
            entry.setCompetence(competence);
            entry.setScore(score);
            entry.setNiveau(BaremeCecrl.niveau(score));
            entry.setSource(source);
            entry.setSourceEventId(eventId + ":" + competence);
            entry.setFeedbackId(feedbackId);
            entry.setDateMesure(now);
            prog.addHistorique(entry);
        });
        prog.setDerniereActivite(now);
        double ecart = progressCalculator.recalculer(prog);
        progressionRepository.save(prog);
        if (ecart <= -seuilBaisse) {
            raiseDropAlert(prog, ecart);
        }
        return true;
    }

    /** feedback.validated : les notes ajustées par le formateur remplacent les notes calculées. */
    public void applyValidatedScores(Long userId, Long feedbackId, Map<Competence, Double> scores) {
        progressionRepository.findByUserId(userId).ifPresent(prog -> {
            prog.getHistoriques().stream()
                    .filter(h -> feedbackId != null && feedbackId.equals(h.getFeedbackId()))
                    .filter(h -> scores.containsKey(h.getCompetence()))
                    .forEach(h -> {
                        h.setScore(scores.get(h.getCompetence()));
                        h.setNiveau(BaremeCecrl.niveau(h.getScore()));
                    });
            progressCalculator.recalculer(prog);
            progressionRepository.save(prog);
        });
    }

    /** simulation.completed : l'examen blanc complet fixe le niveau actuel. */
    public void applySimulationResult(Long userId, NiveauCECRL niveau) {
        Progression prog = findOrCreateProgression(userId);
        prog.setNiveauActuel(niveau);
        prog.setDerniereActivite(LocalDateTime.now());
        prog.setDateMaj(LocalDateTime.now());
        progressionRepository.save(prog);
    }

    private void raiseDropAlert(Progression prog, double ecart) {
        boolean alreadyOpen = prog.getAlertes().stream().anyMatch(a -> a.getType() == TypeAlerte.BAISSE && !a.isTraitee());
        if (alreadyOpen) {
            return;
        }
        AlerteProgression alerte = new AlerteProgression();
        alerte.setType(TypeAlerte.BAISSE);
        alerte.setMessage("Dernière séance inférieure de %.1f points à la moyenne des précédentes.".formatted(-ecart));
        createAlert(prog.getUserId(), alerte);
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
                        "moyenneScores", Math.round(p.getHistoriques().stream().mapToDouble(HistoriqueScore::getScore).average().orElse(0.0) * 10.0) / 10.0,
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
        Long uid = requireUserId(userIdParam, goal.getUserId());
        Progression prog = findOrCreateProgression(uid);
        goal.setProgression(prog);
        return objectifRepository.save(goal);
    }

    public Objectif updateGoal(Long id, ObjectifUpdateRequest updated) {
        Objectif existing = findGoalById(id);
        existing.setNiveauCible(updated.niveauCible());
        existing.setCompetence(updated.competence());
        if (updated.echeance() != null) {
            existing.setEcheance(updated.echeance());
        }
        if (updated.pourcentageAtteint() != null) {
            existing.setPourcentageAtteint(updated.pourcentageAtteint());
        }
        if (updated.statut() != null) {
            existing.setStatut(updated.statut());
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
        Long uid = requireUserId(userIdParam, alerte.getUserId());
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

    public AlerteProgression updateAlert(Long id, AlerteUpdateRequest updated) {
        AlerteProgression existing = findAlertById(id);
        existing.setType(updated.type());
        existing.setMessage(updated.message());
        if (updated.formateurId() != null) {
            existing.setFormateurId(updated.formateurId());
        }
        if (updated.traitee() != null) {
            existing.setTraitee(updated.traitee());
        }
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
        CertificationDto certification = contentClient.getCertificationById(attestation.getCertificationId());
        Long uid = requireUserId(userIdParam, attestation.getUserId());
        Progression prog = findOrCreateProgression(uid);
        verifyLevel(attestation.getNiveau(), certification, prog);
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
        // Les trois compétences les plus faibles, chacune une seule fois
        return progressCalculator.moyennesRecentes(prog).entrySet().stream()
                .sorted(Map.Entry.comparingByValue())
                .limit(3)
                .map(entry -> {
                    String tag = entry.getKey().name().toLowerCase();
                    List<ExerciceDto> exercices = contentClient.getExercises(List.of(tag), null).stream()
                            .filter(ex -> "PUBLIE".equals(ex.getStatut()))
                            .toList();
                    return new RecommendationDto(
                            entry.getKey().name(),
                            Math.round(entry.getValue() * 10.0) / 10.0,
                            tag,
                            prog.getNiveauActuel().name(),
                            exercices
                    );
                })
                .toList();
    }

    private Long requireUserId(Long fromQuery, Long fromBody) {
        Long userId = fromQuery != null ? fromQuery : fromBody;
        if (userId == null) {
            throw new IllegalArgumentException("userId est obligatoire");
        }
        return userId;
    }

    private void verifyLevel(NiveauCECRL demande, CertificationDto certification, Progression prog) {
        if (certification.getNiveauMinimalAttestation() != null
                && demande.compareTo(NiveauCECRL.valueOf(certification.getNiveauMinimalAttestation())) < 0) {
            throw new IllegalStateException("Le niveau " + demande + " est inférieur au minimum exigé par la certification ("
                    + certification.getNiveauMinimalAttestation() + ")");
        }
        if (prog.getNiveauActuel().compareTo(demande) < 0) {
            throw new IllegalStateException("L'apprenant est actuellement au niveau " + prog.getNiveauActuel()
                    + " : une attestation " + demande + " ne peut pas être délivrée");
        }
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
