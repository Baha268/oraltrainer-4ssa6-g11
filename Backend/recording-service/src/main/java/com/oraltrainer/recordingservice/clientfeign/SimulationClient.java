package com.oraltrainer.recordingservice.clientfeign;

import com.oraltrainer.recordingservice.dto.StepStatusDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * Client OpenFeign pour vérifier l'état d'une étape d'examen blanc auprès de simulation-service.
 */
@FeignClient(name = "simulation-service", fallbackFactory = SimulationClientFallback.class)
public interface SimulationClient {

    @GetMapping("/api/simulations/{simulationId}/steps/{stepId}/status")
    StepStatusDto getStepStatus(
            @PathVariable("simulationId") Long simulationId,
            @PathVariable("stepId") Long stepId
    );
}
