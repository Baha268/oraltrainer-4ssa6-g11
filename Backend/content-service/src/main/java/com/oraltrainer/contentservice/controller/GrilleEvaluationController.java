package com.oraltrainer.contentservice.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import com.oraltrainer.contentservice.dto.GrilleUpdateRequest;
import com.oraltrainer.contentservice.config.RestResponses;
import com.oraltrainer.contentservice.entity.GrilleEvaluation;
import com.oraltrainer.contentservice.service.ContentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/rubrics")
@Tag(name = "Grilles d'Évaluation", description = "CRUD des grilles d'évaluation CECRL et de leurs critères pondérés (somme = 100 %)")
public class GrilleEvaluationController {

    private final ContentService contentService;

    public GrilleEvaluationController(ContentService contentService) {
        this.contentService = contentService;
    }

    @GetMapping
    @Operation(summary = "Lister toutes les grilles d'évaluation")
    public List<GrilleEvaluation> findAll() {
        return contentService.findAllRubrics();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Récupérer une grille d'évaluation par ID")
    public GrilleEvaluation findById(@PathVariable Long id) {
        return contentService.findRubricById(id);
    }

    @PreAuthorize("hasRole('admin')")
    @PostMapping
    @Operation(summary = "Créer une grille d'évaluation (la somme des pondérations doit valoir 100 %)")
    public ResponseEntity<GrilleEvaluation> create(@Valid @RequestBody GrilleEvaluation grille) {
        GrilleEvaluation created = contentService.createRubric(grille);
        return RestResponses.created(created, created.getId());
    }

    @PreAuthorize("hasRole('admin')")
    @PutMapping("/{id}")
    @Operation(summary = "Mettre à jour une grille d'évaluation")
    public GrilleEvaluation update(@PathVariable Long id, @Valid @RequestBody GrilleUpdateRequest grille) {
        return contentService.updateRubric(id, grille);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer une grille d'évaluation")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        contentService.deleteRubric(id);
        return ResponseEntity.noContent().build();
    }
}
