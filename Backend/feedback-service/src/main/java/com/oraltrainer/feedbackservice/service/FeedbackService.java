package com.oraltrainer.feedbackservice.service;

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

    public FeedbackService(
            FeedbackRepository feedbackRepository,
            CorrectionRepository correctionRepository,
            RecommandationRepository recommandationRepository,
            RecordingClient recordingClient,
            ContentClient contentClient,
            FeedbackProducer feedbackProducer
    ) {
        this.feedbackRepository = feedbackRepository;
        this.correctionRepository = correctionRepository;
        this.recommandationRepository = recommandationRepository;
        this.recordingClient = recordingClient;
        this.contentClient = contentClient;
        this.feedbackProducer = feedbackProducer;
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
        TranscriptionDto transcription = recordingClient.getTranscription(fb.getRecordingId());
        AnalyseVocaleDto analyseVocale = recordingClient.getAnalysis(fb.getRecordingId());
        ExerciceDto exercice = null;
        GrilleEvaluationDto grille = null;
        if (fb.getExerciseId() != null) {
            exercice = contentClient.getExerciseById(fb.getExerciseId());
            if (exercice != null && exercice.getGrille() != null && exercice.getGrille().getId() != null) {
                grille = contentClient.getRubricById(exercice.getGrille().getId());
            }
        }
        return new FeedbackContextDto(fb, transcription, analyseVocale, exercice, grille);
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
        feedback.setScoresCriteres(feedback.getScoresCriteres());
        feedback.setCorrections(feedback.getCorrections());
        feedback.setRecommandations(feedback.getRecommandations());
        Feedback saved = feedbackRepository.save(feedback);
        feedbackProducer.publishFeedbackGenerated(saved);
        return saved;
    }

    public Feedback update(Long id, Feedback updated) {
        Feedback existing = findById(id);
        feedbackRepository.findByRecordingId(updated.getRecordingId())
                .filter(other -> !other.getId().equals(id))
                .ifPresent(other -> {
                    throw new IllegalStateException("recordingId déjà lié à un autre feedback : " + updated.getRecordingId());
                });
        existing.setUserId(updated.getUserId());
        existing.setRecordingId(updated.getRecordingId());
        existing.setExerciseId(updated.getExerciseId());
        existing.setSimulationId(updated.getSimulationId());
        existing.setScoreGlobal(updated.getScoreGlobal());
        if (updated.getNiveauEstime() != null) {
            existing.setNiveauEstime(updated.getNiveauEstime());
        }
        existing.setScoresCriteres(updated.getScoresCriteres());
        existing.setCorrections(updated.getCorrections());
        existing.setRecommandations(updated.getRecommandations());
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

    public Feedback adjust(Long id, Long formateurId, Feedback adjustment) {
        Feedback existing = findById(id);
        if (adjustment.getScoreGlobal() > 0) {
            existing.setScoreGlobal(adjustment.getScoreGlobal());
        }
        if (adjustment.getNiveauEstime() != null) {
            existing.setNiveauEstime(adjustment.getNiveauEstime());
        }
        if (adjustment.getScoresCriteres() != null && !adjustment.getScoresCriteres().isEmpty()) {
            for (ScoreCritere patch : adjustment.getScoresCriteres()) {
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
