package com.oraltrainer.progressservice.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import com.oraltrainer.progressservice.config.RestResponses;
import com.oraltrainer.progressservice.entity.Attestation;
import com.oraltrainer.progressservice.service.ProgressService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/attestations")
@Tag(name = "Attestations", description = "CRUD et vérification des attestations CECRL délivrées")
public class AttestationController {

    private final ProgressService progressService;

    public AttestationController(ProgressService progressService) {
        this.progressService = progressService;
    }

    @GetMapping
    @Operation(summary = "Lister les attestations (filtre optionnel userId)")
    public List<Attestation> findAll(@RequestParam(required = false) Long userId) {
        return progressService.findAttestations(userId);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Récupérer une attestation par ID")
    public Attestation findById(@PathVariable Long id) {
        return progressService.findAttestationById(id);
    }

    @GetMapping("/verify/{code}")
    @Operation(summary = "Vérifier une attestation par son code unique")
    public Attestation verify(@PathVariable String code) {
        return progressService.verifyAttestation(code);
    }

    @PreAuthorize("hasRole('admin')")
    @PostMapping
    @Operation(summary = "Délivrer une nouvelle attestation")
    public ResponseEntity<Attestation> create(
            @RequestParam(required = false) Long userId,
            @Valid @RequestBody Attestation attestation
    ) {
        Attestation created = progressService.createAttestation(userId, attestation);
        return RestResponses.created(created, created.getId());
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer une attestation")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        progressService.deleteAttestation(id);
        return ResponseEntity.noContent().build();
    }
}
