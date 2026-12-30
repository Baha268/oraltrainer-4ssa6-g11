package com.oraltrainer.apigateway;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "eureka.client.enabled=false", "logging.level.org.springframework.cloud.gateway=INFO", "logging.level.reactor.netty.http.client=INFO"})
class GatewayRoutingTest {

    private static HttpServer recordingService;
    private static final AtomicReference<String> receivedToken = new AtomicReference<>();
    private static final AtomicReference<String> receivedHost = new AtomicReference<>();

    @Autowired
    private WebTestClient client;

    @MockBean
    private ReactiveJwtDecoder jwtDecoder;

    @DynamicPropertySource
    static void fakeRecordingService(DynamicPropertyRegistry registry) throws IOException {
        recordingService = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        recordingService.setExecutor(Executors.newCachedThreadPool());
        recordingService.createContext("/", exchange -> {
            receivedToken.set(exchange.getRequestHeaders().getFirst("Authorization"));
            receivedHost.set(exchange.getRequestHeaders().getFirst("X-Forwarded-Host"));
            if (exchange.getRequestURI().getPath().endsWith("/slow")) {
                pause();
            }
            byte[] body = exchange.getRequestURI().getPath().getBytes();
            exchange.sendResponseHeaders(exchange.getRequestURI().getPath().endsWith("/missing") ? 404 : 200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        recordingService.start();
        registry.add("spring.cloud.discovery.client.simple.instances.RECORDING-SERVICE[0].uri",
                () -> "http://127.0.0.1:" + recordingService.getAddress().getPort());
        // content-service : une instance arrêtée (port fermé) et une qui répond
        int portFerme;
        try (ServerSocket libre = new ServerSocket(0)) {
            portFerme = libre.getLocalPort();
        }
        registry.add("spring.cloud.discovery.client.simple.instances.CONTENT-SERVICE[0].uri", () -> "http://127.0.0.1:" + portFerme);
        registry.add("spring.cloud.discovery.client.simple.instances.CONTENT-SERVICE[1].uri",
                () -> "http://127.0.0.1:" + recordingService.getAddress().getPort());
    }

    private static void pause() {
        try {
            Thread.sleep(1500);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    @AfterAll
    static void stop() {
        recordingService.stop(0);
    }

    @BeforeEach
    void decoder() {
        when(jwtDecoder.decode(anyString())).thenReturn(Mono.error(new BadJwtException("invalide")));
        when(jwtDecoder.decode("valide")).thenReturn(Mono.just(Jwt.withTokenValue("valide").header("alg", "RS256").subject("cherif").build()));
    }

    @Test
    void sansJetonOuAvecUnJetonInvalide401() {
        client.get().uri("/api/recordings").exchange().expectStatus().isUnauthorized()
                .expectHeader().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody().jsonPath("$.title").isEqualTo("Authentification requise");
        client.get().uri("/api/recordings").headers(h -> h.setBearerAuth("faux")).exchange().expectStatus().isUnauthorized();
    }

    @Test
    void laRequeteEtSonJetonSontRelayes() {
        client.get().uri("/api/recordings/1").headers(h -> h.setBearerAuth("valide")).exchange()
                .expectStatus().isOk().expectBody(String.class).isEqualTo("/api/recordings/1");
        assertThat(receivedToken.get()).isEqualTo("Bearer valide");
    }

    @Test
    void leServiceConnaitLAdressePubliqueDeLaGateway() {
        client.get().uri("/api/recordings/1").headers(h -> h.setBearerAuth("valide")).header("Host", "localhost:8090").exchange()
                .expectStatus().isOk();
        assertThat(receivedHost.get()).isEqualTo("localhost:8090");
    }

    @Test
    void un404DuServiceNEstPasRemplaceParLeFallback() {
        client.get().uri("/api/recordings/missing").headers(h -> h.setBearerAuth("valide")).exchange().expectStatus().isNotFound();
    }

    @Test
    void uneInstanceArreteeNeFaitEchouerAucunAppel() {
        for (int i = 0; i < 100; i++) {
            client.get().uri("/api/exercises/1").headers(h -> h.setBearerAuth("valide")).exchange().expectStatus().isOk().expectBody().returnResult();
        }
    }

    @Test
    void uneReponseDePlusDUneSecondeNEstPasCoupee() {
        client.get().uri("/api/recordings/slow").headers(h -> h.setBearerAuth("valide")).exchange().expectStatus().isOk();
    }

    @Test
    void unServiceArreteDonne503PourToutesLesMethodes() {
        client.get().uri("/api/recordings/1/feedback").headers(h -> h.setBearerAuth("valide")).exchange()
                .expectStatus().isEqualTo(503)
                .expectBody().jsonPath("$.service").isEqualTo("feedback-service").jsonPath("$.status").isEqualTo(503);
        client.post().uri("/api/classes").headers(h -> h.setBearerAuth("valide"))
                .contentType(MediaType.APPLICATION_JSON).bodyValue("{}").exchange()
                .expectStatus().isEqualTo(503)
                .expectBody().jsonPath("$.service").isEqualTo("classroom-service");
    }

    @Test
    void leFrontendAngularPeutAppelerLaGateway() {
        client.options().uri("/api/recordings").header("Origin", "http://localhost:4200")
                .header("Access-Control-Request-Method", "POST").header("Access-Control-Request-Headers", "authorization").exchange()
                .expectStatus().isOk().expectHeader().valueEquals("Access-Control-Allow-Origin", "http://localhost:4200");
    }
}
