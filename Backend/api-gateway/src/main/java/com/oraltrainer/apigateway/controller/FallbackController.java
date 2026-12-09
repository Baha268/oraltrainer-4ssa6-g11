package com.oraltrainer.apigateway.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.util.Map;

@RestController
public class FallbackController {

    @GetMapping("/fallback/content")
    public Mono<ResponseEntity<Map<String, Object>>> contentFallback() {
        return Mono.just(ResponseEntity.ok(Map.of(
                "message", "Service Content temporairement indisponible",
                "degraded", true
        )));
    }
}
