package com.oraltrainer.simulationservice.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.oraltrainer.simulationservice.clientfeign.ContentClient;
import com.oraltrainer.simulationservice.config.TestTokens;
import com.oraltrainer.simulationservice.consumer.SimulationEventConsumer;
import com.oraltrainer.simulationservice.dto.OralEvent;
import com.oraltrainer.simulationservice.dto.SujetOralDto;
import com.oraltrainer.simulationservice.entity.EtapeSimulation;
import com.oraltrainer.simulationservice.entity.Simulation;
import com.oraltrainer.simulationservice.entity.StatutEtape;
import com.oraltrainer.simulationservice.entity.TypeEtape;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class SimulationFlowTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private RabbitTemplate rabbitTemplate;
    @MockBean
    private ContentClient contentClient;
    @Autowired
    private SimulationEventConsumer consumer;
    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void lesExamensQuiUtilisentUnSujetSontComptes() throws Exception {
        for (int i = 0; i < 2; i++) {
            read(post("/api/simulations").contentType(MediaType.APPLICATION_JSON)
                    .content("{\"userId\":5,\"certificationId\":1,\"subjectId\":777}"), 201);
        }
        mockMvc.perform(get("/api/simulations/usage?subjectId=777").with(TestTokens.admin()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.nbExamens").value(2));
        mockMvc.perform(get("/api/simulations/usage?subjectId=778").with(TestTokens.admin()))
                .andExpect(jsonPath("$.nbExamens").value(0));
    }

    @Test
    void examenCompletMemeSiUnFeedbackArriveAvantLaFinDeLEtape() throws Exception {
        SujetOralDto sujet = new SujetOralDto();
        sujet.setTitre("Le télétravail");
        sujet.setTheme("Travail");
        sujet.setDureePreparationSec(120);
        when(contentClient.getSubjectById(1L)).thenReturn(sujet);

        JsonNode sim = read(post("/api/simulations").contentType(MediaType.APPLICATION_JSON)
                .content("{\"userId\":5,\"certificationId\":1,\"subjectId\":1}"), 201);
        long id = sim.get("id").asLong();
        long prep = sim.get("etapes").get(0).get("id").asLong();
        long mono = sim.get("etapes").get(1).get("id").asLong();
        long inter = sim.get("etapes").get(2).get("id").asLong();
        assertThat(sim.get("etapes").get(0).get("dureeMaxSec").asInt()).isEqualTo(120);

        read(post("/api/simulations/{id}/start", id), 200);
        read(post("/api/simulations/{id}/steps/{s}/complete", id, prep), 200);
        // Une étape orale ne se termine pas sans enregistrement, et une étape future ne se termine pas
        mockMvc.perform(post("/api/simulations/{id}/steps/{s}/complete", id, mono).with(TestTokens.user())).andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/simulations/{id}/steps/{s}/complete?recordingId=1", id, inter).with(TestTokens.user())).andExpect(status().isConflict());

        consumer.onFeedbackGenerated(feedback(id, mono, 101L, 15.0)); // avant la fin de l'étape
        JsonNode afterMono = read(post("/api/simulations/{id}/steps/{s}/complete?recordingId=101", id, mono), 200);
        assertThat(afterMono.get("etapes").get(2).get("relances").size()).isEqualTo(3);
        assertThat(afterMono.get("etapes").get(2).get("relances").get(0).get("question").asText()).contains("Le télétravail");

        JsonNode waiting = read(post("/api/simulations/{id}/steps/{s}/complete?recordingId=102", id, inter), 200);
        assertThat(waiting.get("statut").asText()).isEqualTo("EN_ATTENTE_FEEDBACK");
        consumer.onFeedbackGenerated(feedback(id, inter, 102L, 14.0));

        mockMvc.perform(get("/api/simulations/{id}", id).with(TestTokens.user()))
                .andExpect(jsonPath("$.statut").value("TERMINEE"))
                .andExpect(jsonPath("$.noteEstimee.scoreGlobal").value(14.5))
                .andExpect(jsonPath("$.noteEstimee.niveauEstime").value("B2"));
        verify(rabbitTemplate).convertAndSend(eq("oral.events"), eq("simulation.completed"), any(Object.class));
    }

    @Test
    void modifierSansStatutNeRemetPasASimulationCreee() throws Exception {
        mockMvc.perform(put("/api/simulations/1").with(TestTokens.admin()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":1,\"certificationId\":1,\"subjectId\":2}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("TERMINEE"))
                .andExpect(jsonPath("$.etapes.length()").value(3))
                .andExpect(jsonPath("$.etapes[2].relances.length()").value(2));
    }

    @Test
    void lesEtapesEnvoyeesSontConservees() throws Exception {
        JsonNode sim = read(post("/api/simulations").contentType(MediaType.APPLICATION_JSON).content("""
                {"userId":5,"certificationId":1,"subjectId":1,"etapes":[
                  {"type":"MONOLOGUE","ordre":1,"dureeMaxSec":60,"relances":[]},
                  {"type":"INTERACTION","ordre":2,"dureeMaxSec":90,"relances":[{"question":"Pourquoi ?","ordre":1}]}]}"""), 201);
        assertThat(sim.get("etapes").size()).isEqualTo(2);
        assertThat(sim.get("etapes").get(1).get("relances").size()).isEqualTo(1);
    }

    @Test
    void leTempsDePreparationNeRepartPasDeZero() {
        EtapeSimulation preparation = new EtapeSimulation();
        preparation.setType(TypeEtape.PREPARATION);
        preparation.setStatut(StatutEtape.EN_COURS);
        preparation.setDureeMaxSec(300);
        Simulation examen = new Simulation();
        examen.addEtape(preparation);
        assertThat(examen.getPreparationRestanteSec()).isNull();
        examen.setDateDebut(LocalDateTime.now().minusSeconds(100));
        assertThat(examen.getPreparationRestanteSec()).isBetween(198L, 200L);
        examen.setDateDebut(LocalDateTime.now().minusHours(1));
        assertThat(examen.getPreparationRestanteSec()).isZero();
        preparation.setStatut(StatutEtape.TERMINEE);
        assertThat(examen.getPreparationRestanteSec()).isNull();
    }

    private OralEvent feedback(long simulationId, long etapeId, long recordingId, double score) {
        return OralEvent.of("feedback.generated", "feedback-service", 5L,
                Map.of("simulationId", simulationId, "etapeId", etapeId, "recordingId", recordingId, "scoreGlobal", score));
    }

    private JsonNode read(MockHttpServletRequestBuilder request, int expected) throws Exception {
        return objectMapper.readTree(mockMvc.perform(request.with(TestTokens.user())).andExpect(status().is(expected))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8));
    }
}
