package com.oraltrainer.simulationservice.controller;

import com.oraltrainer.simulationservice.clientfeign.ContentClient;
import com.oraltrainer.simulationservice.dto.CertificationDto;
import com.oraltrainer.simulationservice.dto.SujetOralDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(value = "/api/simulations/feign", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "OpenFeign Clients", description = "Appels directs aux méthodes OpenFeign (retour JSON)")
public class FeignClientController {

    private final ContentClient contentClient;

    public FeignClientController(ContentClient contentClient) {
        this.contentClient = contentClient;
    }

    @GetMapping("/subjects/{id}")
    @Operation(summary = "Appeler content-service : récupérer un sujet oral en JSON via OpenFeign")
    public SujetOralDto getSubject(@PathVariable Long id) {
        return contentClient.getSubjectById(id);
    }

    @GetMapping("/certifications/{id}")
    @Operation(summary = "Appeler content-service : récupérer une certification en JSON via OpenFeign")
    public CertificationDto getCertification(@PathVariable Long id) {
        return contentClient.getCertificationById(id);
    }
}
