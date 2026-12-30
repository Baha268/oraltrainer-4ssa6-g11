package com.oraltrainer.simulationservice.clientfeign;

import com.oraltrainer.simulationservice.dto.CertificationDto;
import com.oraltrainer.simulationservice.dto.SujetOralDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * Client OpenFeign pour récupérer les sujets et certifications depuis content-service.
 */
@FeignClient(name = "content-service", fallbackFactory = ContentClientFallback.class)
public interface ContentClient {

    @GetMapping("/api/subjects/{id}")
    SujetOralDto getSubjectById(@PathVariable("id") Long id);

    @GetMapping("/api/certifications/{id}")
    CertificationDto getCertificationById(@PathVariable("id") Long id);
}
