package com.oraltrainer.progressservice.clientfeign;

import com.oraltrainer.progressservice.dto.ClasseDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;

/**
 * Client OpenFeign pour retrouver la classe et le formateur d'un apprenant auprès de classroom-service.
 */
@FeignClient(name = "classroom-service", fallbackFactory = ClassroomClientFallback.class)
public interface ClassroomClient {

    @GetMapping("/api/classes/by-learner/{userId}")
    List<ClasseDto> getClassesByLearner(@PathVariable("userId") Long userId);
}
