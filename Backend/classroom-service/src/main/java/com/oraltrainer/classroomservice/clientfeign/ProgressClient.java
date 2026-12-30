package com.oraltrainer.classroomservice.clientfeign;

import com.oraltrainer.classroomservice.dto.ProgressSummaryDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

/**
 * Client OpenFeign pour récupérer les indicateurs agrégés de progression depuis progress-service.
 */
@FeignClient(name = "progress-service", fallbackFactory = ProgressClientFallback.class)
public interface ProgressClient {

    @GetMapping("/api/progress/summary")
    List<ProgressSummaryDto> getProgressSummary(@RequestParam("userIds") List<Long> userIds);
}
