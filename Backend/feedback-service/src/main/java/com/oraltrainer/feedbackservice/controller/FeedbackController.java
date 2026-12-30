package com.oraltrainer.feedbackservice.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import com.oraltrainer.feedbackservice.dto.FeedbackAdjustRequest;
import com.oraltrainer.feedbackservice.dto.FeedbackUpdateRequest;
import com.oraltrainer.feedbackservice.config.RestResponses;
import com.oraltrainer.feedbackservice.dto.FeedbackContextDto;
import com.oraltrainer.feedbackservice.entity.*;
import com.oraltrainer.feedbackservice.service.FeedbackService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@Tag(name = "Feedbacks Pédagogiques", description = "CRUD des feedbacks, scores CECRL, validation/ajustement formateur, corrections et recommandations")
public class FeedbackController {

    private final FeedbackService feedbackService;

    public FeedbackController(FeedbackService feedbackService) {
        this.feedbackService = feedbackService;
    }

    @GetMapping("/api/feedbacks")
    @Operation(summary = "Lister les feedbacks (filtres optionnels userId, statut)")
    public List<Feedback> findAll(
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) StatutFeedback statut
    ) {
        return feedbackService.findAll(userId, statut);
    }

    @GetMapping("/api/feedbacks/{id}")
    @Operation(summary = "Récupérer un feedback par ID")
    public Feedback findById(@PathVariable Long id) {
        return feedbackService.findById(id);
    }

    @GetMapping("/api/feedbacks/{id}/context")
    @Operation(summary = "Consulter le contexte complet d'un feedback (recording + content via OpenFeign)")
    public FeedbackContextDto getContext(@PathVariable Long id) {
        return feedbackService.getContext(id);
    }

    @GetMapping({"/api/feedbacks/by-recording/{recordingId}", "/api/recordings/{recordingId}/feedback"})
    @Operation(summary = "Récupérer le feedback associé à un enregistrement")
    public Feedback findByRecordingId(@PathVariable Long recordingId) {
        return feedbackService.findByRecordingId(recordingId);
    }

    @PreAuthorize("hasRole('admin')")
    @PostMapping("/api/feedbacks")
    @Operation(summary = "Créer ou régénérer un feedback")
    public ResponseEntity<Feedback> create(@Valid @RequestBody Feedback feedback) {
        Feedback created = feedbackService.create(feedback);
        return RestResponses.created(created, created.getId());
    }

    @PreAuthorize("hasRole('admin')")
    @PutMapping("/api/feedbacks/{id}")
    @Operation(summary = "Mettre à jour un feedback")
    public Feedback update(@PathVariable Long id, @Valid @RequestBody FeedbackUpdateRequest feedback) {
        return feedbackService.update(id, feedback);
    }

    @PreAuthorize("hasRole('admin')")
    @PutMapping("/api/feedbacks/{id}/validate")
    @Operation(summary = "Valider un feedback (rôle FORMATEUR)")
    public Feedback validate(@PathVariable Long id, @RequestParam Long formateurId) {
        return feedbackService.validate(id, formateurId);
    }

    @PreAuthorize("hasRole('admin')")
    @PutMapping("/api/feedbacks/{id}/adjust")
    @Operation(summary = "Ajuster les scores et valider un feedback (rôle FORMATEUR)")
    public Feedback adjust(
            @PathVariable Long id,
            @RequestParam Long formateurId,
            @Valid @RequestBody FeedbackAdjustRequest adjustment
    ) {
        return feedbackService.adjust(id, formateurId, adjustment);
    }

    @DeleteMapping("/api/feedbacks/{id}")
    @Operation(summary = "Supprimer un feedback")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        feedbackService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PreAuthorize("hasRole('admin')")
    @PostMapping("/api/feedbacks/{id}/corrections")
    @Operation(summary = "Ajouter une correction linguistique au feedback")
    public ResponseEntity<Correction> addCorrection(@PathVariable Long id, @Valid @RequestBody Correction correction) {
        Correction created = feedbackService.addCorrection(id, correction);
        return RestResponses.created(created, created.getId());
    }

    @DeleteMapping("/api/feedbacks/{id}/corrections/{correctionId}")
    @Operation(summary = "Supprimer une correction d'un feedback")
    public ResponseEntity<Void> deleteCorrection(@PathVariable Long id, @PathVariable Long correctionId) {
        feedbackService.deleteCorrection(id, correctionId);
        return ResponseEntity.noContent().build();
    }

    @PreAuthorize("hasRole('admin')")
    @PostMapping("/api/feedbacks/{id}/recommendations")
    @Operation(summary = "Ajouter une recommandation pédagogique au feedback")
    public ResponseEntity<Recommandation> addRecommendation(@PathVariable Long id, @Valid @RequestBody Recommandation rec) {
        Recommandation created = feedbackService.addRecommendation(id, rec);
        return RestResponses.created(created, created.getId());
    }

    @DeleteMapping("/api/feedbacks/{id}/recommendations/{recId}")
    @Operation(summary = "Supprimer une recommandation d'un feedback")
    public ResponseEntity<Void> deleteRecommendation(@PathVariable Long id, @PathVariable Long recId) {
        feedbackService.deleteRecommendation(id, recId);
        return ResponseEntity.noContent().build();
    }
}
