package com.oraltrainer.contentservice.clientfeign;

import com.oraltrainer.contentservice.config.TestTokens;
import com.sun.net.httpserver.HttpServer;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Supprimer un sujet demande d'abord à simulation-service, ici remplacé par un petit serveur HTTP, s'il est utilisé.
 */
@SpringBootTest
@AutoConfigureMockMvc
class SuppressionSujetTest {

    private static HttpServer simulationService;
    private static final AtomicReference<String> jetonRecu = new AtomicReference<>();
    private static final AtomicReference<String> demande = new AtomicReference<>();
    private static final AtomicInteger appels = new AtomicInteger();
    private static volatile int reponse;
    private static volatile int nbExamens;

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private CircuitBreakerRegistry circuitBreakers;
    @MockBean
    private RabbitTemplate rabbitTemplate;

    @DynamicPropertySource
    static void fauxSimulationService(DynamicPropertyRegistry registry) throws IOException {
        simulationService = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        simulationService.createContext("/", exchange -> {
            appels.incrementAndGet();
            jetonRecu.set(exchange.getRequestHeaders().getFirst("Authorization"));
            demande.set(exchange.getRequestURI().toString());
            byte[] corps = ("{\"subjectId\":1,\"nbExamens\":" + nbExamens + "}").getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(reponse, corps.length);
            exchange.getResponseBody().write(corps);
            exchange.close();
        });
        simulationService.start();
        registry.add("spring.cloud.discovery.client.simple.instances.simulation-service[0].uri",
                () -> "http://127.0.0.1:" + simulationService.getAddress().getPort());
    }

    @AfterAll
    static void arreter() { simulationService.stop(0); }

    @BeforeEach
    void preparer() {
        reponse = 200;
        nbExamens = 0;
        appels.set(0);
        circuitBreakers.getAllCircuitBreakers().forEach(CircuitBreaker::reset);
    }

    @Test
    void unSujetUtiliseNeSeSupprimePas() throws Exception {
        nbExamens = 2;
        String sujet = creerSujet();
        mockMvc.perform(delete(sujet).with(TestTokens.admin()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Ce sujet est utilisé par 2 examen(s) blanc(s) : archivez-le au lieu de le supprimer"));
        mockMvc.perform(get(sujet).with(TestTokens.user())).andExpect(status().isOk());
        assertThat(demande.get()).isEqualTo("/api/simulations/usage?subjectId=" + sujet.substring(sujet.lastIndexOf('/') + 1));
        assertThat(jetonRecu.get()).isEqualTo("Bearer token");
    }

    @Test
    void unSujetLibreSeSupprime() throws Exception {
        String sujet = creerSujet();
        mockMvc.perform(delete(sujet).with(TestTokens.admin())).andExpect(status().isNoContent());
        mockMvc.perform(get(sujet).with(TestTokens.user())).andExpect(status().isNotFound());
    }

    @Test
    void sansReponseLaSuppressionEstRefuseePuisLeCircuitSOuvre() throws Exception {
        reponse = 500;
        String sujet = creerSujet();
        for (int i = 0; i < 8; i++) {
            mockMvc.perform(delete(sujet).with(TestTokens.admin())).andExpect(status().isServiceUnavailable());
        }
        mockMvc.perform(get(sujet).with(TestTokens.user())).andExpect(status().isOk());
        // 5 essais, puis le circuit ouvert répond sans rappeler le service en panne
        assertThat(appels.get()).isEqualTo(5);
    }

    private String creerSujet() throws Exception {
        return mockMvc.perform(post("/api/subjects").with(TestTokens.admin()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titre\":\"Sujet à supprimer\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getHeader("Location");
    }
}
