package com.oraltrainer.simulationservice.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import com.oraltrainer.simulationservice.dto.SimulationUpdateRequest;
import com.oraltrainer.simulationservice.config.RestResponses;
import com.oraltrainer.simulationservice.dto.SimulationDetailDto;
import com.oraltrainer.simulationservice.dto.UtilisationSujetDto;
import com.oraltrainer.simulationservice.entity.*;
import com.oraltrainer.simulationservice.service.SimulationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/simulations")
@Tag(name = "Simulations (Examens Blancs)", description = "CRUD et orchestration des examens blancs en 3 étapes")
public class SimulationController {

    private final SimulationService simulationService;

    public SimulationController(SimulationService simulationService) {
        this.simulationService = simulationService;
    }

    @GetMapping
    @Operation(summary = "Lister les simulations (filtres optionnels userId, statut)")
    public List<Simulation> findAll(
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) StatutSimulation statut
    ) {
        return simulationService.findAll(userId, statut);
    }

    @GetMapping("/usage")
    @Operation(summary = "Compter les examens qui utilisent un sujet (appelé par content-service)")
    public UtilisationSujetDto usage(@RequestParam Long subjectId) {
        return simulationService.getSubjectUsage(subjectId);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Récupérer une simulation par ID")
    public Simulation findById(@PathVariable Long id) {
        return simulationService.findById(id);
    }

    @GetMapping("/{id}/details")
    @Operation(summary = "Consulter une simulation enrichie avec le sujet et la certification via OpenFeign")
    public SimulationDetailDto getDetails(@PathVariable Long id) {
        return simulationService.getDetails(id);
    }

    @PostMapping
    @Operation(summary = "Créer une simulation (initialise automatiquement les 3 étapes)")
    public ResponseEntity<Simulation> create(@Valid @RequestBody Simulation simulation) {
        Simulation created = simulationService.create(simulation);
        return RestResponses.created(created, created.getId());
    }

    @PreAuthorize("hasRole('admin')")
    @PutMapping("/{id}")
    @Operation(summary = "Mettre à jour une simulation")
    public Simulation update(@PathVariable Long id, @Valid @RequestBody SimulationUpdateRequest simulation) {
        return simulationService.update(id, simulation);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer une simulation")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        simulationService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/start")
    @Operation(summary = "Démarrer une simulation (passe l'étape PREPARATION à EN_COURS)")
    public Simulation start(@PathVariable Long id) {
        return simulationService.start(id);
    }

    @PostMapping("/{id}/steps/{stepId}/complete")
    @Operation(summary = "Terminer une étape et passer à l'étape suivante")
    public Simulation completeStep(
            @PathVariable Long id,
            @PathVariable Long stepId,
            @RequestParam(required = false) Long recordingId
    ) {
        return simulationService.completeStep(id, stepId, recordingId);
    }

    @GetMapping("/{id}/steps/{stepId}/status")
    @Operation(summary = "Vérifier le statut d'une étape (appelé par recording-service)")
    public Map<String, Object> getStepStatus(@PathVariable Long id, @PathVariable Long stepId) {
        return simulationService.getStepStatus(id, stepId);
    }

    @GetMapping("/{id}/steps/{stepId}/prompts")
    @Operation(summary = "Lister les relances examinateur d'une étape")
    public List<RelanceExaminateur> getPrompts(@PathVariable Long id, @PathVariable Long stepId) {
        return simulationService.getPrompts(id, stepId);
    }

    @PreAuthorize("hasRole('admin')")
    @PostMapping("/{id}/steps/{stepId}/prompts")
    @Operation(summary = "Ajouter une relance examinateur (étape INTERACTION uniquement)")
    public ResponseEntity<RelanceExaminateur> addPrompt(
            @PathVariable Long id,
            @PathVariable Long stepId,
            @Valid @RequestBody RelanceExaminateur prompt
    ) {
        RelanceExaminateur created = simulationService.addPrompt(id, stepId, prompt);
        return RestResponses.created(created, created.getId());
    }

    @DeleteMapping("/{id}/steps/{stepId}/prompts/{promptId}")
    @Operation(summary = "Supprimer une relance examinateur")
    public ResponseEntity<Void> deletePrompt(
            @PathVariable Long id,
            @PathVariable Long stepId,
            @PathVariable Long promptId
    ) {
        simulationService.deletePrompt(id, stepId, promptId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/result")
    @Operation(summary = "Consulter la note estimée de la simulation")
    public NoteEstimee getResult(@PathVariable Long id) {
        return simulationService.getResult(id);
    }

    @PreAuthorize("hasRole('admin')")
    @PutMapping("/{id}/result")
    @Operation(summary = "Enregistrer la note estimée et clôturer la simulation")
    public NoteEstimee upsertResult(@PathVariable Long id, @Valid @RequestBody NoteEstimee noteEstimee) {
        return simulationService.upsertResult(id, noteEstimee);
    }
}
