package com.oraltrainer.progressservice.controller;

import com.oraltrainer.progressservice.dto.RecommendationDto;
import com.oraltrainer.progressservice.service.ProgressService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/recommendations")
@Tag(name = "Recommandations Dynamiques", description = "Calcul à la demande des compétences à renforcer pour un apprenant")
public class RecommendationController {

    private final ProgressService progressService;

    public RecommendationController(ProgressService progressService) {
        this.progressService = progressService;
    }

    @GetMapping("/{userId}")
    @Operation(summary = "Recommander des exercices ciblés depuis content-service via OpenFeign")
    public List<RecommendationDto> recommend(@PathVariable Long userId) {
        return progressService.getRecommendations(userId);
    }
}
