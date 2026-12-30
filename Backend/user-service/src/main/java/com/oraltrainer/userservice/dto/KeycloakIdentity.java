package com.oraltrainer.userservice.dto;

import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;
import java.util.Map;

/**
 * Informations d'identité lues dans le JWT Keycloak de l'utilisateur connecté.
 */
public record KeycloakIdentity(String subject, String email, boolean emailVerified, String firstName, String lastName, boolean admin) {

    public static KeycloakIdentity from(Jwt jwt) {
        String username = jwt.getClaimAsString("preferred_username");
        Map<String, Object> realmAccess = jwt.getClaimAsMap("realm_access");
        boolean admin = realmAccess != null && realmAccess.get("roles") instanceof List<?> roles && roles.contains("admin");
        return new KeycloakIdentity(
                jwt.getSubject(),
                jwt.getClaimAsString("email"),
                Boolean.TRUE.equals(jwt.getClaimAsBoolean("email_verified")),
                orDefault(jwt.getClaimAsString("given_name"), username),
                orDefault(jwt.getClaimAsString("family_name"), "OralTrain"),
                admin);
    }

    private static String orDefault(String value, String fallback) {
        if (value != null && !value.isBlank()) {
            return value;
        }
        return fallback != null && !fallback.isBlank() ? fallback : "Utilisateur";
    }
}
