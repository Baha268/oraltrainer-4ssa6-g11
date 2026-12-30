package com.oraltrainer.simulationservice.clientfeign;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.oraltrainer.simulationservice.exception.ResourceNotFoundException;
import com.oraltrainer.simulationservice.exception.ServiceIndisponibleException;
import feign.Response;
import feign.codec.ErrorDecoder;
import org.springframework.security.access.AccessDeniedException;

import java.io.IOException;
import java.io.InputStream;

/**
 * Traduit la réponse d'erreur d'un service distant en exception métier :
 * 404, 400 et 409 gardent leur sens, une panne (5xx) devient ServiceIndisponibleException.
 */
public class RemoteErrorDecoder implements ErrorDecoder {

    private final ObjectMapper objectMapper;

    public RemoteErrorDecoder(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public Exception decode(String methodKey, Response response) {
        String detail = readDetail(response);
        return switch (response.status()) {
            case 400 -> new IllegalArgumentException(detail != null ? detail : "Requête distante invalide");
            case 401, 403 -> new AccessDeniedException("Accès refusé par le service distant (" + methodKey + ")");
            case 404 -> new ResourceNotFoundException(detail != null ? detail : "Ressource distante introuvable");
            case 409 -> new IllegalStateException(detail != null ? detail : "Conflit sur le service distant");
            default -> new ServiceIndisponibleException("Le service distant a répondu " + response.status() + " (" + methodKey + ")");
        };
    }

    private String readDetail(Response response) {
        if (response.body() == null) {
            return null;
        }
        try (InputStream body = response.body().asInputStream()) {
            JsonNode detail = objectMapper.readTree(body).path("detail");
            return detail.isTextual() ? detail.asText() : null;
        } catch (IOException ex) {
            return null;
        }
    }
}
