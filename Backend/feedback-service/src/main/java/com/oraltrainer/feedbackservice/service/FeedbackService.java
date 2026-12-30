package com.oraltrainer.feedbackservice.service;

import com.oraltrainer.feedbackservice.exception.ServiceIndisponibleException;
import com.oraltrainer.feedbackservice.dto.FeedbackAdjustRequest;
import com.oraltrainer.feedbackservice.dto.FeedbackUpdateRequest;
import com.oraltrainer.feedbackservice.clientfeign.ContentClient;
import com.oraltrainer.feedbackservice.clientfeign.RecordingClient;
import com.oraltrainer.feedbackservice.dto.AnalyseVocaleDto;
import com.oraltrainer.feedbackservice.dto.ExerciceDto;
import com.oraltrainer.feedbackservice.dto.FeedbackContextDto;
import com.oraltrainer.feedbackservice.dto.GrilleEvaluationDto;
import com.oraltrainer.feedbackservice.dto.TranscriptionDto;
import com.oraltrainer.feedbackservice.entity.*;
import com.oraltrainer.feedbackservice.exception.ResourceNotFoundException;
import com.oraltrainer.feedbackservice.producer.FeedbackProducer;
import com.oraltrainer.feedbackservice.repository.CorrectionRepository;
import com.oraltrainer.feedbackservice.repository.FeedbackRepository;
import com.oraltrainer.feedbackservice.repository.RecommandationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Service métier de gestion des feedbacks pédagogiques, validation formateur, corrections et recommandations.
 */
@Service
@Transactional
public class FeedbackService {

    private final FeedbackRepository feedbackRepository;
    private final CorrectionRepository correctionRepository;
    private final RecommandationRepository recommandationRepository;
    private final RecordingClient recordingClient;
    private final ContentClient contentClient;
    private final FeedbackProducer feedbackProducer;
    private final FeedbackGenerator feedbackGenerator;

    public FeedbackService(
            FeedbackRepository feedbackRepository,
            CorrectionRepository correctionRepository,
            RecommandationRepository recommandationRepository,
            RecordingClient recordingClient,
            ContentClient contentClient,
            FeedbackProducer feedbackProducer,
            FeedbackGenerator feedbackGenerator
    ) {
        this.feedbackRepository = feedbackRepository;
        this.correctionRepository = correctionRepository;
        this.recommandationRepository = recommandationRepository;
        this.recordingClient = recordingClient;
        this.contentClient = contentClient;
        this.feedbackProducer = feedbackProducer;
        this.feedbackGenerator = feedbackGenerator;
    }

    @Transactional(readOnly = true)
    public List<Feedback> findAll(Long userId, StatutFeedback statut) {
        if (userId != null && statut != null) {
            return feedbackRepository.findByUserIdAndStatut(userId, statut);
        }
        if (userId != null) {
            return feedbackRepository.findByUserId(userId);
        }
        if (statut != null) {
            return feedbackRepository.findByStatut(statut);
        }
        return feedbackRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Feedback findById(Long id) {
        return feedbackRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Feedback introuvable : id=" + id));
    }

    @Transactional(readOnly = true)
    public Feedback findByRecordingId(Long recordingId) {
        return feedbackRepository.findByRecordingId(recordingId)
                .orElseThrow(() -> new ResourceNotFoundException("Aucun feedback trouvé pour recordingId=" + recordingId));
    }

    @Transactional(readOnly = true)
    public FeedbackContextDto getContext(Long id) {
        Feedback fb = findById(id);
        boolean partial = false;
        TranscriptionDto transcription = null;
        AnalyseVocaleDto analyseVocale = null;
        try {
            transcription = optional(() -> recordingClient.getTranscription(fb.getRecordingId()));
            analyseVocale = optional(() -> recordingClient.getAnalysis(fb.getRecordingId()));
        } catch (ServiceIndisponibleException ex) {
            partial = true;
        }
        ExerciceDto exercice = null;
        GrilleEvaluationDto grille = null;
        if (fb.getExerciseId() != null) {
            exercice = optional(() -> contentClient.getExerciseById(fb.getExerciseId()));
            grille = rubricOf(exercice);
            partial = partial || (exercice != null && exercice.isIndisponible());
        }
        FeedbackContextDto context = new FeedbackContextDto(fb, transcription, analyseVocale, exercice, grille);
        context.setDonneesPartielles(partial);
        return context;
    }

    /**
     * Génération automatique après recording.analysed. Les données sont lues chez les autres services
     * avec OpenFeign ; si recording-service est arrêté, l'exception fait rejouer le message par RabbitMQ.
     */
    public Optional<Feedback> generate(Long recordingId, Long userId, Long exerciseId, Long simulationId, Long etapeId) {
        if (feedbackRepository.existsByRecordingId(recordingId)) {
            return Optional.empty();
        }
        AnalyseVocaleDto analyse = optional(() -> recordingClient.getAnalysis(recordingId));
        TranscriptionDto transcription = optional(() -> recordingClient.getTranscription(recordingId));
        ExerciceDto exercice = exerciseId != null ? optional(() -> contentClient.getExerciseById(exerciseId)) : null;

        Feedback feedback = new Feedback();
        feedback.setUserId(userId);
        feedback.setRecordingId(recordingId);
        feedback.setExerciseId(exerciseId);
        feedback.setSimulationId(simulationId);
        feedback.setEtapeId(etapeId);
        if (!feedbackGenerator.remplir(feedback, analyse, transcription, rubricOf(exercice))) {
            return Optional.empty();
        }
        Feedback saved = feedbackRepository.save(feedback);
        feedbackProducer.publishFeedbackGenerated(saved);
        return Optional.of(saved);
    }

    private GrilleEvaluationDto rubricOf(ExerciceDto exercice) {
        if (exercice == null || exercice.getGrille() == null || exercice.getGrille().getId() == null) {
            return null;
        }
        return optional(() -> contentClient.getRubricById(exercice.getGrille().getId()));
    }

    /** Une donnée facultative absente chez le service distant (404) ne bloque pas le feedback. */
    private static <T> T optional(Supplier<T> remoteCall) {
        try {
            return remoteCall.get();
        } catch (ResourceNotFoundException ex) {
            return null;
        }
    }

    public Feedback create(Feedback feedback) {
        if (feedbackRepository.existsByRecordingId(feedback.getRecordingId())) {
            throw new IllegalStateException("Un feedback existe déjà pour recordingId=" + feedback.getRecordingId());
        }
        if (feedback.getDateGeneration() == null) {
            feedback.setDateGeneration(LocalDateTime.now());
        }
        if (feedback.getStatut() == null) {
            feedback.setStatut(StatutFeedback.GENERE);
        }
        Feedback saved = feedbackRepository.save(feedback);
        feedbackProducer.publishFeedbackGenerated(saved);
        return saved;
    }

    public Feedback update(Long id, FeedbackUpdateRequest updated) {
        Feedback existing = findById(id);
        feedbackRepository.findByRecordingId(updated.recordingId())
                .filter(other -> !other.getId().equals(id))
                .ifPresent(other -> {
                    throw new IllegalStateException("recordingId déjà lié à un autre feedback : " + updated.recordingId());
                });
        existing.setUserId(updated.userId());
        existing.setRecordingId(updated.recordingId());
        if (updated.exerciseId() != null) {
            existing.setExerciseId(updated.exerciseId());
        }
        if (updated.simulationId() != null) {
            existing.setSimulationId(updated.simulationId());
        }
        if (updated.scoreGlobal() != null) {
            existing.setScoreGlobal(updated.scoreGlobal());
        }
        if (updated.niveauEstime() != null) {
            existing.setNiveauEstime(updated.niveauEstime());
        }
        if (updated.scoresCriteres() != null) {
            existing.setScoresCriteres(updated.scoresCriteres());
        }
        if (updated.corrections() != null) {
            existing.setCorrections(updated.corrections());
        }
        if (updated.recommandations() != null) {
            existing.setRecommandations(updated.recommandations());
        }
        return feedbackRepository.save(existing);
    }

    public Feedback validate(Long id, Long formateurId) {
        Feedback existing = findById(id);
        existing.setStatut(StatutFeedback.VALIDE);
        existing.setValidePar(formateurId);
        existing.setDateValidation(LocalDateTime.now());
        Feedback saved = feedbackRepository.save(existing);
        feedbackProducer.publishFeedbackValidated(saved);
        return saved;
    }

    public Feedback adjust(Long id, Long formateurId, FeedbackAdjustRequest adjustment) {
        Feedback existing = findById(id);
        boolean criteriaAdjusted = adjustment.scoresCriteres() != null && !adjustment.scoresCriteres().isEmpty();
        if (criteriaAdjusted) {
            for (ScoreCritere patch : adjustment.scoresCriteres()) {
                existing.getScoresCriteres().stream()
                        .filter(sc -> sc.getCritere() == patch.getCritere())
                        .findFirst()
                        .ifPresent(sc -> {
                            sc.setScoreAjuste(patch.getScoreAjuste() != null ? patch.getScoreAjuste() : patch.getScore());
                            if (patch.getCommentaire() != null) {
                                sc.setCommentaire(patch.getCommentaire());
                            }
                        });
            }
        }
        if (adjustment.scoreGlobal() != null) {
            existing.setScoreGlobal(adjustment.scoreGlobal());
        } else if (criteriaAdjusted) {
            existing.setScoreGlobal(FeedbackGenerator.moyennePonderee(existing.getScoresCriteres()));
        }
        existing.setNiveauEstime(adjustment.niveauEstime() != null
                ? adjustment.niveauEstime()
                : BaremeCecrl.niveau(existing.getScoreGlobal()));
        existing.setStatut(StatutFeedback.AJUSTE);
        existing.setValidePar(formateurId);
        existing.setDateValidation(LocalDateTime.now());
        Feedback saved = feedbackRepository.save(existing);
        feedbackProducer.publishFeedbackValidated(saved);
        return saved;
    }

    public void delete(Long id) {
        Feedback existing = findById(id);
        feedbackRepository.delete(existing);
    }

    public Correction addCorrection(Long feedbackId, Correction correction) {
        Feedback existing = findById(feedbackId);
        existing.addCorrection(correction);
        return correctionRepository.save(correction);
    }

    public void deleteCorrection(Long feedbackId, Long correctionId) {
        Feedback existing = findById(feedbackId);
        Correction target = existing.getCorrections().stream()
                .filter(c -> c.getId().equals(correctionId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Correction introuvable : id=" + correctionId));
        existing.getCorrections().remove(target);
        correctionRepository.delete(target);
    }

    public Recommandation addRecommendation(Long feedbackId, Recommandation recommandation) {
        Feedback existing = findById(feedbackId);
        existing.addRecommandation(recommandation);
        return recommandationRepository.save(recommandation);
    }

    public void deleteRecommendation(Long feedbackId, Long recId) {
        Feedback existing = findById(feedbackId);
        Recommandation target = existing.getRecommandations().stream()
                .filter(r -> r.getId().equals(recId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Recommandation introuvable : id=" + recId));
        existing.getRecommandations().remove(target);
        recommandationRepository.delete(target);
    }
}
