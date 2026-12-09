package com.oraltrainer.contentservice.controller;

import com.oraltrainer.contentservice.entity.Certification;
import com.oraltrainer.contentservice.service.ContentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/certifications")
@Tag(name = "Certifications", description = "CRUD des certifications linguistiques (DELF, TCF, IELTS...)")
public class CertificationController {

    private final ContentService contentService;

    public CertificationController(ContentService contentService) {
        this.contentService = contentService;
    }

    @GetMapping
    @Operation(summary = "Lister toutes les certifications")
    public List<Certification> findAll() {
        return contentService.findAllCertifications();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Récupérer une certification par ID")
    @ApiResponse(responseCode = "200", description = "Certification trouvée")
    @ApiResponse(responseCode = "404", description = "Certification introuvable")
    public Certification findById(@PathVariable Long id) {
        return contentService.findCertificationById(id);
    }

    @PostMapping
    @Operation(summary = "Créer une nouvelle certification")
    @ApiResponse(responseCode = "201", description = "Certification créée")
    public ResponseEntity<Certification> create(@Valid @RequestBody Certification cert) {
        return ResponseEntity.status(HttpStatus.CREATED).body(contentService.createCertification(cert));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Mettre à jour une certification existante")
    public Certification update(@PathVariable Long id, @Valid @RequestBody Certification cert) {
        return contentService.updateCertification(id, cert);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer une certification")
    @ApiResponse(responseCode = "204", description = "Certification supprimée")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        contentService.deleteCertification(id);
        return ResponseEntity.noContent().build();
    }
}
