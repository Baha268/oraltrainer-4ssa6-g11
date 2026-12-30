package com.oraltrainer.classroomservice.clientfeign;

import com.oraltrainer.classroomservice.dto.SujetOralDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * Client OpenFeign pour vérifier les sujets de parcours auprès de content-service.
 */
@FeignClient(name = "content-service", fallbackFactory = ContentClientFallback.class)
public interface ContentClient {

    @GetMapping("/api/subjects/{id}")
    SujetOralDto getSubjectById(@PathVariable("id") Long id);
}
