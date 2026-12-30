package com.oraltrainer.progressservice.controller;

import com.oraltrainer.progressservice.dto.ObjectifUpdateRequest;
import com.oraltrainer.progressservice.config.RestResponses;
import com.oraltrainer.progressservice.entity.Objectif;
import com.oraltrainer.progressservice.service.ProgressService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/goals")
@Tag(name = "Objectifs", description = "CRUD des objectifs pédagogiques CECRL")
public class ObjectifController {

    private final ProgressService progressService;

    public ObjectifController(ProgressService progressService) {
        this.progressService = progressService;
    }

    @GetMapping
    @Operation(summary = "Lister les objectifs (filtre optionnel userId)")
    public List<Objectif> findAll(@RequestParam(required = false) Long userId) {
        return progressService.findGoals(userId);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Récupérer un objectif par ID")
    public Objectif findById(@PathVariable Long id) {
        return progressService.findGoalById(id);
    }

    @PostMapping
    @Operation(summary = "Créer un objectif")
    public ResponseEntity<Objectif> create(@RequestParam(required = false) Long userId, @Valid @RequestBody Objectif goal) {
        Objectif created = progressService.createGoal(userId, goal);
        return RestResponses.created(created, created.getId());
    }

    @PutMapping("/{id}")
    @Operation(summary = "Mettre à jour un objectif")
    public Objectif update(@PathVariable Long id, @Valid @RequestBody ObjectifUpdateRequest goal) {
        return progressService.updateGoal(id, goal);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer un objectif")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        progressService.deleteGoal(id);
        return ResponseEntity.noContent().build();
    }
}
