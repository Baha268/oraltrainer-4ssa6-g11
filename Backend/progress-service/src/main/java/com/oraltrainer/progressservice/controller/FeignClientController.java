package com.oraltrainer.progressservice.controller;

import com.oraltrainer.progressservice.clientfeign.ClassroomClient;
import com.oraltrainer.progressservice.clientfeign.ContentClient;
import com.oraltrainer.progressservice.dto.CertificationDto;
import com.oraltrainer.progressservice.dto.ClasseDto;
import com.oraltrainer.progressservice.dto.ExerciceDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(value = "/api/progress/feign", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "OpenFeign Clients", description = "Appels directs aux méthodes OpenFeign (retour JSON)")
public class FeignClientController {

    private final ContentClient contentClient;
    private final ClassroomClient classroomClient;

    public FeignClientController(ContentClient contentClient, ClassroomClient classroomClient) {
        this.contentClient = contentClient;
        this.classroomClient = classroomClient;
    }

    @GetMapping("/certifications/{id}")
    @Operation(summary = "Appeler content-service : récupérer une certification en JSON via OpenFeign")
    public CertificationDto getCertification(@PathVariable Long id) {
        return contentClient.getCertificationById(id);
    }

    @GetMapping("/exercises")
    @Operation(summary = "Appeler content-service : rechercher des exercices par tags et niveau en JSON via OpenFeign")
    public List<ExerciceDto> getExercises(
            @RequestParam(required = false) List<String> tags,
            @RequestParam(required = false) String niveau
    ) {
        return contentClient.getExercises(tags, niveau);
    }

    @GetMapping("/classes/by-learner/{userId}")
    @Operation(summary = "Appeler classroom-service : lister les classes d'un apprenant en JSON via OpenFeign")
    public List<ClasseDto> getClassesByLearner(@PathVariable Long userId) {
        return classroomClient.getClassesByLearner(userId);
    }
}
