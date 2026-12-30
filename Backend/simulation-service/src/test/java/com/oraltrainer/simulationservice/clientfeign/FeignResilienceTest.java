package com.oraltrainer.simulationservice.clientfeign;

import com.oraltrainer.simulationservice.config.TestTokens;
import com.sun.net.httpserver.HttpServer;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class FeignResilienceTest {

    @Autowired
    private MockMvc mockMvc;

    private static HttpServer contentService;
    private static final AtomicReference<String> receivedToken = new AtomicReference<>();
    private static final AtomicInteger calls = new AtomicInteger();
    private static volatile int answer = 200;

    @Autowired
    private ContentClient contentClient;

    @Autowired
    private CircuitBreakerRegistry circuitBreakers;

    @DynamicPropertySource
    static void fakeContentService(DynamicPropertyRegistry registry) throws IOException {
        contentService = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        contentService.createContext("/", exchange -> {
            calls.incrementAndGet();
            receivedToken.set(exchange.getRequestHeaders().getFirst("Authorization"));
            boolean tokenRequest = exchange.getRequestURI().getPath().equals("/token");
            int status = tokenRequest ? 200 : answer;
            byte[] body = (tokenRequest ? "{\"access_token\":\"jeton-de-service\",\"token_type\":\"Bearer\",\"expires_in\":300}" : answer == 200 ? "{\"id\":1,\"titre\":\"Sujet distant\",\"dureePreparationSec\":60}"
                    : "{\"detail\":\"Sujet oral introuvable : id=1\"}").getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        contentService.start();
        registry.add("spring.cloud.discovery.client.simple.instances.content-service[0].uri",
                () -> "http://127.0.0.1:" + contentService.getAddress().getPort());
        registry.add("spring.security.oauth2.client.provider.keycloak.token-uri",
                () -> "http://127.0.0.1:" + contentService.getAddress().getPort() + "/token");
    }

    @AfterAll
    static void stop() { contentService.stop(0); }

    @BeforeEach
    void reset() {
        answer = 200;
        calls.set(0);
        circuitBreakers.getAllCircuitBreakers().forEach(CircuitBreaker::reset);
    }

    @Test
    void leJetonDeLUtilisateurEstTransmis() throws Exception {
        mockMvc.perform(get("/api/simulations/feign/subjects/1").with(TestTokens.user()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.titre").value("Sujet distant"));
        assertThat(receivedToken.get()).isEqualTo("Bearer token");
    }

    @Test
    void unTraitementRabbitMqUtiliseLeJetonDuService() {
        assertThat(contentClient.getSubjectById(1L).getTitre()).isEqualTo("Sujet distant");
        assertThat(receivedToken.get()).isEqualTo("Bearer jeton-de-service");
    }

    @Test
    void un404DistantResteUn404EtNOuvrePasLeCircuit() throws Exception {
        answer = 404;
        for (int i = 0; i < 12; i++) {
            mockMvc.perform(get("/api/simulations/feign/subjects/1").with(TestTokens.user()))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.detail").value("Sujet oral introuvable : id=1"));
        }
        assertThat(calls.get()).isEqualTo(12);
    }

    @Test
    void uneNouvellePanneDonneLeFallbackPuisOuvreLeCircuit() throws Exception {
        answer = 500;
        for (int i = 0; i < 12; i++) {
            mockMvc.perform(get("/api/simulations/1/details").with(TestTokens.user()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.sujet.indisponible").value(true))
                    .andExpect(jsonPath("$.simulation.id").value(1));
        }
        // 5 essais par méthode puis circuit ouvert : le service en panne n'est plus sollicité
        assertThat(calls.get()).isEqualTo(10);
        assertThat(circuitBreakers.getAllCircuitBreakers()).anyMatch(cb -> cb.getState() == CircuitBreaker.State.OPEN);
    }
}
