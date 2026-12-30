package com.oraltrainer.classroomservice.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import com.oraltrainer.classroomservice.dto.EtablissementUpdateRequest;
import com.oraltrainer.classroomservice.config.RestResponses;
import com.oraltrainer.classroomservice.entity.Etablissement;
import com.oraltrainer.classroomservice.service.ClassroomService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/establishments")
@Tag(name = "Établissements", description = "CRUD des établissements partenaires")
public class EtablissementController {

    private final ClassroomService classroomService;

    public EtablissementController(ClassroomService classroomService) {
        this.classroomService = classroomService;
    }

    @GetMapping
    @Operation(summary = "Lister tous les établissements")
    public List<Etablissement> findAll() {
        return classroomService.findAllEstablishments();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Récupérer un établissement par ID")
    public Etablissement findById(@PathVariable Long id) {
        return classroomService.findEstablishmentById(id);
    }

    @PreAuthorize("hasRole('admin')")
    @PostMapping
    @Operation(summary = "Créer un établissement")
    public ResponseEntity<Etablissement> create(@Valid @RequestBody Etablissement etablissement) {
        Etablissement created = classroomService.createEstablishment(etablissement);
        return RestResponses.created(created, created.getId());
    }

    @PreAuthorize("hasRole('admin')")
    @PutMapping("/{id}")
    @Operation(summary = "Mettre à jour un établissement")
    public Etablissement update(@PathVariable Long id, @Valid @RequestBody EtablissementUpdateRequest etablissement) {
        return classroomService.updateEstablishment(id, etablissement);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer un établissement")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        classroomService.deleteEstablishment(id);
        return ResponseEntity.noContent().build();
    }
}
