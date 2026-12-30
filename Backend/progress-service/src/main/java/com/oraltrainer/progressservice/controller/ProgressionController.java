package com.oraltrainer.progressservice.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import com.oraltrainer.progressservice.dto.ProgressionUpdateRequest;
import com.oraltrainer.progressservice.config.RestResponses;
import com.oraltrainer.progressservice.entity.HistoriqueScore;
import com.oraltrainer.progressservice.entity.Progression;
import com.oraltrainer.progressservice.service.ProgressService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/progress")
@Tag(name = "Progression", description = "CRUD du carnet de progression, historique de scores, tendances et résumé de classe")
public class ProgressionController {

    private final ProgressService progressService;

    public ProgressionController(ProgressService progressService) {
        this.progressService = progressService;
    }

    @GetMapping
    @Operation(summary = "Lister toutes les progressions")
    public List<Progression> findAll() {
        return progressService.findAllProgressions();
    }

    @GetMapping("/summary")
    @Operation(summary = "Agrégat de progression pour un ensemble d'apprenants (utilisé par classroom-service)")
    public List<Map<String, Object>> summary(@RequestParam(required = false) List<Long> userIds) {
        return progressService.getSummary(userIds);
    }

    @GetMapping("/{userId}")
    @Operation(summary = "Consulter la progression complète d'un apprenant")
    public Progression findByUserId(@PathVariable Long userId) {
        return progressService.findByUserId(userId);
    }

    @PreAuthorize("hasRole('admin')")
    @PostMapping
    @Operation(summary = "Créer un carnet de progression")
    public ResponseEntity<Progression> create(@Valid @RequestBody Progression progression) {
        Progression created = progressService.createProgression(progression);
        return RestResponses.created(created, created.getUserId());
    }

    @PreAuthorize("hasRole('admin')")
    @PutMapping("/{userId}")
    @Operation(summary = "Mettre à jour la progression d'un apprenant")
    public Progression update(@PathVariable Long userId, @Valid @RequestBody ProgressionUpdateRequest progression) {
        return progressService.updateProgression(userId, progression);
    }

    @DeleteMapping("/{userId}")
    @Operation(summary = "Supprimer la progression d'un apprenant")
    public ResponseEntity<Void> delete(@PathVariable Long userId) {
        progressService.deleteProgression(userId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{userId}/history")
    @Operation(summary = "Consulter l'historique des scores par compétence")
    public List<HistoriqueScore> history(@PathVariable Long userId) {
        return progressService.getHistory(userId);
    }

    @PreAuthorize("hasRole('admin')")
    @PostMapping("/{userId}/history")
    @Operation(summary = "Ajouter un point d'historique (idempotent sur sourceEventId)")
    public ResponseEntity<HistoriqueScore> addHistory(@PathVariable Long userId, @Valid @RequestBody HistoriqueScore entry) {
        HistoriqueScore created = progressService.addHistory(userId, entry);
        return RestResponses.createdAt(created, "/api/progress/{userId}/history", userId);
    }

    @GetMapping("/{userId}/trend")
    @Operation(summary = "Calculer la tendance de progression (HAUSSE / STABLE / BAISSE)")
    public Map<String, Object> trend(@PathVariable Long userId) {
        return progressService.getTrend(userId);
    }
}
