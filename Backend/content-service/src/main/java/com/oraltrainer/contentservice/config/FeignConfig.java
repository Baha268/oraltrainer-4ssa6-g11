package com.oraltrainer.contentservice.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.oraltrainer.contentservice.clientfeign.RemoteErrorDecoder;
import feign.RequestInterceptor;
import feign.codec.ErrorDecoder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

/**
 * Les appels OpenFeign transportent le JWT de l'utilisateur. Ce service n'écoute aucun message RabbitMQ :
 * il y a donc toujours un utilisateur, et pas besoin d'un jeton de service.
 */
@Configuration
public class FeignConfig {

    @Bean
    public RequestInterceptor bearerTokenInterceptor() {
        return template -> {
            if (SecurityContextHolder.getContext().getAuthentication() instanceof JwtAuthenticationToken user) {
                template.header(HttpHeaders.AUTHORIZATION, "Bearer " + user.getToken().getTokenValue());
            }
        };
    }

    @Bean
    public ErrorDecoder remoteErrorDecoder(ObjectMapper objectMapper) {
        return new RemoteErrorDecoder(objectMapper);
    }
}
