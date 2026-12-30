package com.oraltrainer.feedbackservice.clientfeign;

import com.oraltrainer.feedbackservice.dto.ExerciceDto;
import com.oraltrainer.feedbackservice.dto.GrilleEvaluationDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * Client OpenFeign pour lire les exercices et grilles CECRL depuis content-service.
 */
@FeignClient(name = "content-service", fallbackFactory = ContentClientFallback.class)
public interface ContentClient {

    @GetMapping("/api/exercises/{id}")
    ExerciceDto getExerciseById(@PathVariable("id") Long id);

    @GetMapping("/api/rubrics/{id}")
    GrilleEvaluationDto getRubricById(@PathVariable("id") Long id);
}
