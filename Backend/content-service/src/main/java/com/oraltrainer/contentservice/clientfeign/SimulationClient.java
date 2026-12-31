package com.oraltrainer.contentservice.clientfeign;

import com.oraltrainer.contentservice.dto.UtilisationSujetDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Client OpenFeign pour savoir si un sujet est déjà utilisé dans un examen blanc, avant de le supprimer.
 */
@FeignClient(name = "simulation-service", fallbackFactory = SimulationClientFallback.class)
public interface SimulationClient {

    @GetMapping("/api/simulations/usage")
    UtilisationSujetDto getSubjectUsage(@RequestParam("subjectId") Long subjectId);
}
