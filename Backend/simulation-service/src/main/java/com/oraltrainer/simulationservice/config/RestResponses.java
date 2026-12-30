package com.oraltrainer.simulationservice.config;

import org.springframework.http.ResponseEntity;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

/**
 * Réponse 201 Created avec l'en-tête Location de la ressource créée.
 */
public final class RestResponses {

    private RestResponses() {}

    /** Location = URL appelée + /{id}. Derrière la Gateway, X-Forwarded-* donne l'adresse publique. */
    public static <T> ResponseEntity<T> created(T body, Object id) {
        URI location = ServletUriComponentsBuilder.fromCurrentRequestUri().path("/{id}").buildAndExpand(id).toUri();
        return ResponseEntity.created(location).body(body);
    }

    public static <T> ResponseEntity<T> createdAt(T body, String path, Object... values) {
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath().path(path).buildAndExpand(values).toUri();
        return ResponseEntity.created(location).body(body);
    }
}
