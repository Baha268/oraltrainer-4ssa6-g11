package com.oraltrainer.progressservice.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import com.oraltrainer.progressservice.dto.AlerteUpdateRequest;
import com.oraltrainer.progressservice.config.RestResponses;
import com.oraltrainer.progressservice.entity.AlerteProgression;
import com.oraltrainer.progressservice.service.ProgressService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/alerts")
@Tag(name = "Alertes de Progression", description = "CRUD et traitement des alertes formateur")
public class AlerteController {

    private final ProgressService progressService;

    public AlerteController(ProgressService progressService) {
        this.progressService = progressService;
    }

    @GetMapping
    @Operation(summary = "Lister les alertes (filtres optionnels userId, formateurId, traitee)")
    public List<AlerteProgression> findAll(
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) Long formateurId,
            @RequestParam(required = false) Boolean traitee
    ) {
        return progressService.findAlerts(userId, formateurId, traitee);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Récupérer une alerte par ID")
    public AlerteProgression findById(@PathVariable Long id) {
        return progressService.findAlertById(id);
    }

    @PreAuthorize("hasRole('admin')")
    @PostMapping
    @Operation(summary = "Créer une alerte de progression")
    public ResponseEntity<AlerteProgression> create(
            @RequestParam(required = false) Long userId,
            @Valid @RequestBody AlerteProgression alerte
    ) {
        AlerteProgression created = progressService.createAlert(userId, alerte);
        return RestResponses.created(created, created.getId());
    }

    @PreAuthorize("hasRole('admin')")
    @PutMapping("/{id}")
    @Operation(summary = "Mettre à jour une alerte")
    public AlerteProgression update(@PathVariable Long id, @Valid @RequestBody AlerteUpdateRequest alerte) {
        return progressService.updateAlert(id, alerte);
    }

    @PreAuthorize("hasRole('admin')")
    @PutMapping("/{id}/resolve")
    @Operation(summary = "Marquer une alerte comme traitée")
    public AlerteProgression resolve(@PathVariable Long id) {
        return progressService.resolveAlert(id);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer une alerte")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        progressService.deleteAlert(id);
        return ResponseEntity.noContent().build();
    }
}
