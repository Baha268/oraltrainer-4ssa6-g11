package com.oraltrainer.simulationservice.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Ajoute à la documentation le bouton Authorize (JWT) et les réponses d'erreur communes.
 */
@Configuration
public class OpenApiSecurityConfig {

    private static final String SCHEME = "bearerAuth";

    @Bean
    public OpenApiCustomizer securityAndErrorsCustomizer() {
        return openApi -> {
            if (openApi.getComponents() == null) {
                openApi.setComponents(new Components());
            }
            openApi.getComponents()
                    .addSecuritySchemes(SCHEME, new SecurityScheme()
                            .type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")
                            .description("Jeton d'accès délivré par Keycloak (realm OralTrainRealm)"))
                    .addSchemas("ProblemDetail", new Schema<>().type("object")
                            .addProperty("title", new StringSchema())
                            .addProperty("status", new IntegerSchema())
                            .addProperty("detail", new StringSchema())
                            .addProperty("instance", new StringSchema()));
            openApi.addSecurityItem(new SecurityRequirement().addList(SCHEME));
            if (openApi.getPaths() != null) {
                openApi.getPaths().forEach((path, item) -> item.readOperationsMap()
                        .forEach((method, operation) -> documentErrors(path, method, operation)));
            }
        };
    }

    private void documentErrors(String path, PathItem.HttpMethod method, Operation operation) {
        boolean hasBody = operation.getRequestBody() != null;
        if (hasBody || path.contains("{")) {
            add(operation, "400", "Requête invalide");
        }
        add(operation, "401", "Jeton JWT absent, invalide ou expiré");
        add(operation, "403", "Rôle insuffisant");
        if (path.contains("{")) {
            add(operation, "404", "Ressource introuvable");
        }
        if (method == PathItem.HttpMethod.POST || method == PathItem.HttpMethod.PUT) {
            add(operation, "409", "Conflit avec l'état actuel de la ressource");
        }
    }

    private void add(Operation operation, String code, String description) {
        ApiResponse documented = operation.getResponses().get(code);
        if (documented == null) {
            operation.getResponses().addApiResponse(code, new ApiResponse().description(description)
                    .content(new Content().addMediaType("application/problem+json",
                            new MediaType().schema(new Schema<>().$ref("#/components/schemas/ProblemDetail")))));
        }
    }
}
