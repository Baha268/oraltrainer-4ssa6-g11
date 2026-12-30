package com.oraltrainer.progressservice.clientfeign;

import com.oraltrainer.progressservice.dto.CertificationDto;
import com.oraltrainer.progressservice.dto.ExerciceDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

/**
 * Client OpenFeign pour consulter les certifications et exercices ciblés depuis content-service.
 */
@FeignClient(name = "content-service", fallbackFactory = ContentClientFallback.class)
public interface ContentClient {

    @GetMapping("/api/certifications/{id}")
    CertificationDto getCertificationById(@PathVariable("id") Long id);

    @GetMapping("/api/exercises")
    List<ExerciceDto> getExercises(
            @RequestParam(value = "tags", required = false) List<String> tags,
            @RequestParam(value = "niveau", required = false) String niveau
    );
}
