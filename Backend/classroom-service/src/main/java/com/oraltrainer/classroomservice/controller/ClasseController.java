package com.oraltrainer.classroomservice.controller;

import com.oraltrainer.classroomservice.dto.ClassDashboardDto;
import com.oraltrainer.classroomservice.entity.*;
import com.oraltrainer.classroomservice.service.ClassroomService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/classes")
@Tag(name = "Classes, Inscriptions & Parcours", description = "CRUD des classes, inscriptions d'apprenants, parcours assignés, commentaires et tableau de bord")
public class ClasseController {

    private final ClassroomService classroomService;

    public ClasseController(ClassroomService classroomService) {
        this.classroomService = classroomService;
    }

    @GetMapping
    @Operation(summary = "Lister les classes (filtres optionnels establishmentId, formateurId)")
    public List<Classe> findAll(
            @RequestParam(required = false) Long establishmentId,
            @RequestParam(required = false) Long formateurId
    ) {
        return classroomService.findClasses(establishmentId, formateurId);
    }

    @GetMapping("/by-learner/{userId}")
    @Operation(summary = "Lister les classes d'un apprenant")
    public List<Classe> findByLearner(@PathVariable Long userId) {
        return classroomService.findClassesByLearner(userId);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Récupérer une classe par ID")
    public Classe findById(@PathVariable Long id) {
        return classroomService.findClassById(id);
    }

    @GetMapping("/{id}/dashboard")
    @Operation(summary = "Calculer le tableau de bord de classe (user-service + progress-service via OpenFeign)")
    public ClassDashboardDto dashboard(@PathVariable Long id) {
        return classroomService.getDashboard(id);
    }

    @PostMapping
    @Operation(summary = "Créer une classe")
    public ResponseEntity<Classe> create(@Valid @RequestBody Classe classe) {
        return ResponseEntity.status(HttpStatus.CREATED).body(classroomService.createClass(classe));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Mettre à jour une classe")
    public Classe update(@PathVariable Long id, @Valid @RequestBody Classe classe) {
        return classroomService.updateClass(id, classe);
    }

    @PutMapping("/{id}/close")
    @Operation(summary = "Fermer une classe")
    public Classe close(@PathVariable Long id) {
        return classroomService.closeClass(id);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer une classe")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        classroomService.deleteClass(id);
        return ResponseEntity.noContent().build();
    }

    // --- Inscriptions ---

    @GetMapping("/{id}/enrollments")
    @Operation(summary = "Lister les inscriptions d'une classe")
    public List<Inscription> findEnrollments(@PathVariable Long id) {
        return classroomService.findEnrollments(id);
    }

    @PostMapping("/{id}/enrollments")
    @Operation(summary = "Inscrire un apprenant dans une classe (unicité classe + apprenant)")
    public ResponseEntity<Inscription> addEnrollment(@PathVariable Long id, @Valid @RequestBody Inscription inscription) {
        return ResponseEntity.status(HttpStatus.CREATED).body(classroomService.addEnrollment(id, inscription));
    }

    @DeleteMapping("/{id}/enrollments/{enrollmentId}")
    @Operation(summary = "Désinscrire un apprenant d'une classe")
    public ResponseEntity<Void> deleteEnrollment(@PathVariable Long id, @PathVariable Long enrollmentId) {
        classroomService.deleteEnrollment(id, enrollmentId);
        return ResponseEntity.noContent().build();
    }

    // --- Parcours assignés ---

    @GetMapping("/{id}/paths")
    @Operation(summary = "Lister les parcours assignés d'une classe")
    public List<ParcoursAssigne> findPaths(@PathVariable Long id) {
        return classroomService.findPaths(id);
    }

    @PostMapping("/{id}/paths")
    @Operation(summary = "Assigner un parcours pédagogique à une classe")
    public ResponseEntity<ParcoursAssigne> addPath(@PathVariable Long id, @Valid @RequestBody ParcoursAssigne path) {
        return ResponseEntity.status(HttpStatus.CREATED).body(classroomService.addPath(id, path));
    }

    @PutMapping("/{id}/paths/{pathId}")
    @Operation(summary = "Modifier un parcours assigné")
    public ParcoursAssigne updatePath(@PathVariable Long id, @PathVariable Long pathId, @Valid @RequestBody ParcoursAssigne path) {
        return classroomService.updatePath(id, pathId, path);
    }

    @DeleteMapping("/{id}/paths/{pathId}")
    @Operation(summary = "Retirer un parcours assigné d'une classe")
    public ResponseEntity<Void> deletePath(@PathVariable Long id, @PathVariable Long pathId) {
        classroomService.deletePath(id, pathId);
        return ResponseEntity.noContent().build();
    }

    // --- Commentaires formateur ---

    @GetMapping("/{id}/comments")
    @Operation(summary = "Lister les commentaires du formateur pour une classe")
    public List<CommentaireFormateur> findComments(@PathVariable Long id) {
        return classroomService.findComments(id);
    }

    @PostMapping("/{id}/comments")
    @Operation(summary = "Ajouter un commentaire formateur")
    public ResponseEntity<CommentaireFormateur> addComment(
            @PathVariable Long id,
            @Valid @RequestBody CommentaireFormateur comment
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(classroomService.addComment(id, comment));
    }

    @PutMapping("/{id}/comments/{commentId}")
    @Operation(summary = "Modifier un commentaire formateur")
    public CommentaireFormateur updateComment(
            @PathVariable Long id,
            @PathVariable Long commentId,
            @Valid @RequestBody CommentaireFormateur comment
    ) {
        return classroomService.updateComment(id, commentId, comment);
    }

    @DeleteMapping("/{id}/comments/{commentId}")
    @Operation(summary = "Supprimer un commentaire formateur")
    public ResponseEntity<Void> deleteComment(@PathVariable Long id, @PathVariable Long commentId) {
        classroomService.deleteComment(id, commentId);
        return ResponseEntity.noContent().build();
    }
}
