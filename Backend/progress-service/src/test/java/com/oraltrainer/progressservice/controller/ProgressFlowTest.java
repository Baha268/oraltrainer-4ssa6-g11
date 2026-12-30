package com.oraltrainer.progressservice.controller;

import com.oraltrainer.progressservice.clientfeign.ClassroomClient;
import com.oraltrainer.progressservice.clientfeign.ContentClient;
import com.oraltrainer.progressservice.config.TestTokens;
import com.oraltrainer.progressservice.consumer.ProgressEventConsumer;
import com.oraltrainer.progressservice.dto.CertificationDto;
import com.oraltrainer.progressservice.dto.ClasseDto;
import com.oraltrainer.progressservice.dto.OralEvent;
import com.oraltrainer.progressservice.exception.ServiceIndisponibleException;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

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
class ProgressFlowTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private RabbitTemplate rabbitTemplate;
    @MockBean
    private ContentClient contentClient;
    @MockBean
    private ClassroomClient classroomClient;
    @Autowired
    private ProgressEventConsumer consumer;

    @Test
    void chaqueCritereEstEnregistreUneSeuleFoisEtUneBaisseAlerteLeFormateur() throws Exception {
        ClasseDto classe = new ClasseDto();
        classe.setFormateurId(2L);
        when(classroomClient.getClassesByLearner(20L)).thenReturn(List.of(classe));

        OralEvent first = feedback(20L, 200, 15, 16);
        consumer.onOralEvent(first);
        consumer.onOralEvent(first); // message livré deux fois
        mockMvc.perform(get("/api/progress/20").with(TestTokens.user()))
                .andExpect(jsonPath("$.historiques.length()").value(2))
                .andExpect(jsonPath("$.niveauActuel").value("B2"))
                .andExpect(jsonPath("$.tendance").value("STABLE"));

        Thread.sleep(5);
        consumer.onOralEvent(feedback(20L, 201, 9, 10));
        mockMvc.perform(get("/api/progress/20").with(TestTokens.user()))
                .andExpect(jsonPath("$.historiques.length()").value(4))
                .andExpect(jsonPath("$.tendance").value("BAISSE"))
                .andExpect(jsonPath("$.alertes[0].type").value("BAISSE"))
                .andExpect(jsonPath("$.alertes[0].formateurId").value(2));
        verify(rabbitTemplate).convertAndSend(eq("oral.events"), eq("progress.alert.raised"), any(Object.class));

        // Le formateur corrige la note : la mesure est remplacée, pas ajoutée
        consumer.onOralEvent(OralEvent.of("feedback.validated", "feedback-service", 20L,
                Map.of("feedbackId", 201, "scoresParCritere", Map.of("FLUIDITE", 17.0, "LEXIQUE", 17.0))));
        mockMvc.perform(get("/api/progress/20").with(TestTokens.user()))
                .andExpect(jsonPath("$.historiques.length()").value(4))
                .andExpect(jsonPath("$.tendance").value("HAUSSE"));
    }

    @Test
    void laTendanceCompareLesMemesCompetences() throws Exception {
        consumer.onOralEvent(feedback(22L, 220, Map.of("FLUIDITE", 14.0, "COHERENCE", 15.2)));
        Thread.sleep(5);
        // Les deux compétences déjà mesurées montent ; les nouvelles, plus faibles, ne font pas une baisse
        consumer.onOralEvent(feedback(22L, 221, Map.of("FLUIDITE", 15.4, "COHERENCE", 16.0, "INTONATION", 9.0, "GRAMMAIRE", 9.0)));
        mockMvc.perform(get("/api/progress/22").with(TestTokens.user())).andExpect(jsonPath("$.tendance").value("HAUSSE"));
        mockMvc.perform(get("/api/progress/summary?userIds=22").with(TestTokens.user()))
                .andExpect(jsonPath("$[0].moyenneScores").value(13.1));
    }

    @Test
    void lObjectifAvanceAvecLesNotes() throws Exception {
        String location = mockMvc.perform(post("/api/goals?userId=21").with(TestTokens.user()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"niveauCible\":\"B2\",\"competence\":\"FLUIDITE\",\"echeance\":\"2099-01-01\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getHeader("Location");
        consumer.onOralEvent(feedback(21L, 210, 11.6, 12));
        mockMvc.perform(get(location).with(TestTokens.user()))
                .andExpect(jsonPath("$.pourcentageAtteint").value(80.0)).andExpect(jsonPath("$.statut").value("EN_COURS"));
        mockMvc.perform(put(location).with(TestTokens.user()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"niveauCible\":\"B2\",\"competence\":\"FLUIDITE\"}"))
                .andExpect(jsonPath("$.pourcentageAtteint").value(80.0)).andExpect(jsonPath("$.echeance").value("2099-01-01"));
    }

    @Test
    void uneAttestationExigeLeNiveauAtteint() throws Exception {
        CertificationDto delf = new CertificationDto();
        delf.setNiveauMinimalAttestation("B2");
        when(contentClient.getCertificationById(1L)).thenReturn(delf);
        String c1 = "{\"certificationId\":1,\"niveau\":\"C1\"}";
        String b1 = "{\"certificationId\":1,\"niveau\":\"B1\"}";
        String b2 = "{\"certificationId\":1,\"niveau\":\"B2\"}";
        mockMvc.perform(post("/api/attestations?userId=1").with(TestTokens.admin()).contentType(MediaType.APPLICATION_JSON).content(c1)).andExpect(status().isConflict());
        mockMvc.perform(post("/api/attestations?userId=1").with(TestTokens.admin()).contentType(MediaType.APPLICATION_JSON).content(b1)).andExpect(status().isConflict());
        mockMvc.perform(post("/api/attestations?userId=1").with(TestTokens.admin()).contentType(MediaType.APPLICATION_JSON).content(b2)).andExpect(status().isCreated());
        when(contentClient.getCertificationById(2L)).thenThrow(new ServiceIndisponibleException("content-service ne répond pas"));
        mockMvc.perform(post("/api/attestations?userId=1").with(TestTokens.admin()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"certificationId\":2,\"niveau\":\"B2\"}")).andExpect(status().isServiceUnavailable());
    }

    @Test
    void creerUneProgressionGardeSonHistoriqueEtLAlerteGardeSonFormateur() throws Exception {
        mockMvc.perform(post("/api/progress").with(TestTokens.admin()).contentType(MediaType.APPLICATION_JSON).content("""
                        {"userId":30,"historiques":[{"competence":"LEXIQUE","score":12,"niveau":"B1"}],
                         "objectifs":[{"niveauCible":"B2","competence":"LEXIQUE"}]}"""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.historiques.length()").value(1)).andExpect(jsonPath("$.objectifs.length()").value(1));
        mockMvc.perform(put("/api/alerts/1").with(TestTokens.admin()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"STAGNATION\",\"message\":\"Nouveau texte\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.formateurId").value(2));
        mockMvc.perform(post("/api/alerts").with(TestTokens.admin()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"type\":\"INACTIVITE\",\"message\":\"x\"}")).andExpect(status().isBadRequest());
    }

    private OralEvent feedback(Long userId, int feedbackId, double fluidite, double lexique) {
        return feedback(userId, feedbackId, Map.of("FLUIDITE", fluidite, "LEXIQUE", lexique));
    }

    private OralEvent feedback(Long userId, int feedbackId, Map<String, Double> scores) {
        return OralEvent.of("feedback.generated", "feedback-service", userId,
                Map.of("feedbackId", feedbackId, "scoreGlobal", 10, "scoresParCritere", scores));
    }
}
