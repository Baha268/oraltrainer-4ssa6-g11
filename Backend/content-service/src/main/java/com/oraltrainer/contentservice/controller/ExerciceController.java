package com.oraltrainer.contentservice.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import com.oraltrainer.contentservice.dto.ExerciceUpdateRequest;
import com.oraltrainer.contentservice.config.RestResponses;
import com.oraltrainer.contentservice.entity.Exercice;
import com.oraltrainer.contentservice.entity.NiveauCECRL;
import com.oraltrainer.contentservice.entity.StatutPublication;
import com.oraltrainer.contentservice.service.ContentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/exercises")
@Tag(name = "Exercices", description = "CRUD des exercices d'entraînement oral avec recherche par tags et niveau CECRL")
public class ExerciceController {

    private final ContentService contentService;

    public ExerciceController(ContentService contentService) {
        this.contentService = contentService;
    }

    @GetMapping
    @Operation(summary = "Lister les exercices (filtres optionnels tags, niveau, statut)")
    public List<Exercice> findAll(
            @RequestParam(required = false) List<String> tags,
            @RequestParam(required = false) NiveauCECRL niveau,
            @RequestParam(required = false) StatutPublication statut
    ) {
        return contentService.findExercises(tags, niveau, statut);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Récupérer un exercice par ID")
    public Exercice findById(@PathVariable Long id) {
        return contentService.findExerciseById(id);
    }

    @PreAuthorize("hasRole('admin')")
    @PostMapping
    @Operation(summary = "Créer un exercice")
    public ResponseEntity<Exercice> create(@Valid @RequestBody Exercice exercice) {
        Exercice created = contentService.createExercise(exercice);
        return RestResponses.created(created, created.getId());
    }

    @PreAuthorize("hasRole('admin')")
    @PutMapping("/{id}")
    @Operation(summary = "Modifier un exercice")
    public Exercice update(@PathVariable Long id, @Valid @RequestBody ExerciceUpdateRequest exercice) {
        return contentService.updateExercise(id, exercice);
    }

    @PreAuthorize("hasRole('admin')")
    @PutMapping("/{id}/publish")
    @Operation(summary = "Publier un exercice")
    public Exercice publish(@PathVariable Long id) {
        return contentService.changeExerciseStatus(id, StatutPublication.PUBLIE);
    }

    @PreAuthorize("hasRole('admin')")
    @PutMapping("/{id}/archive")
    @Operation(summary = "Archiver un exercice")
    public Exercice archive(@PathVariable Long id) {
        return contentService.changeExerciseStatus(id, StatutPublication.ARCHIVE);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer un exercice")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        contentService.deleteExercise(id);
        return ResponseEntity.noContent().build();
    }
}
