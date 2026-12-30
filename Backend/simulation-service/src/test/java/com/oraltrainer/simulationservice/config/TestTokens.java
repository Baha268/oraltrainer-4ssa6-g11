package com.oraltrainer.simulationservice.config;

import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.List;
import java.util.Map;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

/**
 * Jetons de test avec la même structure que ceux de Keycloak : les rôles passent par le vrai convertisseur.
 */
public final class TestTokens {

    private TestTokens() {}

    public static RequestPostProcessor admin() { return withRole("admin", "baha"); }

    public static RequestPostProcessor user() { return withRole("user", "cherif"); }

    private static RequestPostProcessor withRole(String role, String username) {
        return jwt()
                .jwt(token -> token.subject("kc-test-" + username)
                        .claim("preferred_username", username)
                        .claim("realm_access", Map.of("roles", List.of(role))))
                .authorities(SecurityConfig::extractKeycloakRoles);
    }
}
