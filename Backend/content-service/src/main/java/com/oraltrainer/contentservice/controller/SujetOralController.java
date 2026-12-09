package com.oraltrainer.contentservice.controller;

import com.oraltrainer.contentservice.entity.StatutPublication;
import com.oraltrainer.contentservice.entity.SujetOral;
import com.oraltrainer.contentservice.service.ContentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/subjects")
@Tag(name = "Sujets Oraux", description = "CRUD et cycle de publication des sujets d'oral")
public class SujetOralController {

    private final ContentService contentService;

    public SujetOralController(ContentService contentService) {
        this.contentService = contentService;
    }

    @GetMapping
    @Operation(summary = "Lister les sujets oraux (filtres optionnels certificationId, statut)")
    public List<SujetOral> findAll(
            @RequestParam(required = false) Long certificationId,
            @RequestParam(required = false) StatutPublication statut
    ) {
        return contentService.findSubjects(certificationId, statut);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Récupérer un sujet oral par ID")
    public SujetOral findById(@PathVariable Long id) {
        return contentService.findSubjectById(id);
    }

    @PostMapping
    @Operation(summary = "Créer un sujet oral")
    public ResponseEntity<SujetOral> create(@Valid @RequestBody SujetOral sujet) {
        return ResponseEntity.status(HttpStatus.CREATED).body(contentService.createSubject(sujet));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier un sujet oral")
    public SujetOral update(@PathVariable Long id, @Valid @RequestBody SujetOral sujet) {
        return contentService.updateSubject(id, sujet);
    }

    @PutMapping("/{id}/publish")
    @Operation(summary = "Publier un sujet oral")
    public SujetOral publish(@PathVariable Long id) {
        return contentService.changeSubjectStatus(id, StatutPublication.PUBLIE);
    }

    @PutMapping("/{id}/archive")
    @Operation(summary = "Archiver un sujet oral")
    public SujetOral archive(@PathVariable Long id) {
        return contentService.changeSubjectStatus(id, StatutPublication.ARCHIVE);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer un sujet oral")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        contentService.deleteSubject(id);
        return ResponseEntity.noContent().build();
    }
}
