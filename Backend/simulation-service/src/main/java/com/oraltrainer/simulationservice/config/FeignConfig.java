package com.oraltrainer.simulationservice.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.oraltrainer.simulationservice.clientfeign.RemoteErrorDecoder;
import com.oraltrainer.simulationservice.exception.ServiceIndisponibleException;
import feign.RequestInterceptor;
import feign.codec.ErrorDecoder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.AuthorizedClientServiceOAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.OAuth2AuthorizeRequest;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

/**
 * Les appels OpenFeign transportent un JWT : celui de l'utilisateur pour une requête HTTP,
 * celui du service (client_credentials) pour un traitement déclenché par RabbitMQ.
 */
@Configuration
public class FeignConfig {

    private static final String REGISTRATION = "oraltrain-service";

    @Bean
    public OAuth2AuthorizedClientManager serviceTokenManager(
            ClientRegistrationRepository registrations, OAuth2AuthorizedClientService clients) {
        return new AuthorizedClientServiceOAuth2AuthorizedClientManager(registrations, clients);
    }

    @Bean
    public RequestInterceptor bearerTokenInterceptor(OAuth2AuthorizedClientManager serviceTokenManager) {
        return template -> template.header(HttpHeaders.AUTHORIZATION, "Bearer " + currentToken(serviceTokenManager));
    }

    @Bean
    public ErrorDecoder remoteErrorDecoder(ObjectMapper objectMapper) {
        return new RemoteErrorDecoder(objectMapper);
    }

    private String currentToken(OAuth2AuthorizedClientManager manager) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication instanceof JwtAuthenticationToken user) {
            return user.getToken().getTokenValue();
        }
        OAuth2AuthorizedClient client = manager.authorize(OAuth2AuthorizeRequest
                .withClientRegistrationId(REGISTRATION)
                .principal("simulation-service")
                .build());
        if (client == null) {
            throw new ServiceIndisponibleException("Keycloak n'a pas délivré de jeton de service");
        }
        return client.getAccessToken().getTokenValue();
    }
}
