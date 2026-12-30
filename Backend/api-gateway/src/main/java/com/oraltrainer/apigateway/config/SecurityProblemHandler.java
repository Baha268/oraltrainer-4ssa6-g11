package com.oraltrainer.apigateway.config;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.web.reactive.function.client.WebClientException;
import org.springframework.web.server.WebExceptionHandler;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.server.ServerAuthenticationEntryPoint;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.net.URI;
import java.time.Instant;

/**
 * 401 (jeton refusé) et 503 (Keycloak arrêté) de la Gateway au même format Problem Details que celui des microservices.
 */
@Component
@Order(-2)
public class SecurityProblemHandler implements ServerAuthenticationEntryPoint, WebExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(SecurityProblemHandler.class);

    private final ObjectMapper objectMapper;

    public SecurityProblemHandler(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public Mono<Void> commence(ServerWebExchange exchange, AuthenticationException ex) {
        exchange.getResponse().getHeaders().set(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
        return write(exchange, HttpStatus.UNAUTHORIZED, "Authentification requise",
                "Un jeton Keycloak valide est nécessaire (en-tête Authorization: Bearer).");
    }

    /** Keycloak arrêté : ses clés publiques ne peuvent pas être lues, le jeton n'est ni valide ni invalide. */
    @Override
    public Mono<Void> handle(ServerWebExchange exchange, Throwable ex) {
        if (!(ex instanceof IllegalStateException && ex.getCause() instanceof WebClientException)) {
            return Mono.error(ex);
        }
        log.warn("Clés publiques de Keycloak inaccessibles : {}", ex.getCause().getMessage());
        exchange.getResponse().getHeaders().set(HttpHeaders.RETRY_AFTER, "10");
        return write(exchange, HttpStatus.SERVICE_UNAVAILABLE, "Service indisponible",
                "Keycloak ne répond pas : votre connexion ne peut pas être vérifiée pour le moment.");
    }

    private Mono<Void> write(ServerWebExchange exchange, HttpStatus status, String title, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        problem.setInstance(URI.create(exchange.getRequest().getPath().value()));
        problem.setProperty("message", detail);
        problem.setProperty("timestamp", Instant.now());

        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(status);
        response.getHeaders().setContentType(MediaType.APPLICATION_PROBLEM_JSON);
        try {
            byte[] body = objectMapper.writeValueAsBytes(problem);
            return response.writeWith(Mono.just(response.bufferFactory().wrap(body)));
        } catch (JsonProcessingException e) {
            return response.setComplete();
        }
    }
}
