package com.oraltrainer.feedbackservice.controller;

import com.oraltrainer.feedbackservice.clientfeign.ContentClient;
import com.oraltrainer.feedbackservice.clientfeign.RecordingClient;
import com.oraltrainer.feedbackservice.config.TestTokens;
import com.oraltrainer.feedbackservice.consumer.FeedbackEventConsumer;
import com.oraltrainer.feedbackservice.dto.AnalyseVocaleDto;
import com.oraltrainer.feedbackservice.dto.CritereEvaluationDto;
import com.oraltrainer.feedbackservice.dto.ExerciceDto;
import com.oraltrainer.feedbackservice.dto.GrilleEvaluationDto;
import com.oraltrainer.feedbackservice.dto.OralEvent;
import com.oraltrainer.feedbackservice.dto.TranscriptionDto;
import com.oraltrainer.feedbackservice.exception.ResourceNotFoundException;
import com.oraltrainer.feedbackservice.exception.ServiceIndisponibleException;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class FeedbackFlowTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private RabbitTemplate rabbitTemplate;
    @MockBean
    private RecordingClient recordingClient;
    @MockBean
    private ContentClient contentClient;
    @Autowired
    private FeedbackEventConsumer consumer;

    @Test
    void leFeedbackEstCalculeAvecLesDonneesDesAutresServices() throws Exception {
        when(recordingClient.getAnalysis(50L)).thenReturn(analyse(12, 10));
        when(recordingClient.getTranscription(50L)).thenReturn(transcription("D'abord, si j'aurais le choix, je travaillerais à la maison parce que "
                + "les trajets sont longs. Cependant, le contact avec les collègues reste important pour créer une vraie équipe."));
        when(contentClient.getExerciseById(1L)).thenReturn(exercice());
        when(contentClient.getRubricById(9L)).thenReturn(grille("FLUIDITE", 50, "GRAMMAIRE", 50));

        OralEvent event = OralEvent.of("recording.analysed", "recording-service", 5L, Map.of("recordingId", 50, "exerciseId", 1));
        consumer.onRecordingAnalysed(event);
        consumer.onRecordingAnalysed(event); // message livré deux fois

        // Grille de l'exercice : (12 x 50 + 13,5 x 50) / 100 = 12,8
        mockMvc.perform(get("/api/recordings/50/feedback").with(TestTokens.user()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.scoresCriteres.length()").value(2))
                .andExpect(jsonPath("$.scoreGlobal").value(12.8))
                .andExpect(jsonPath("$.niveauEstime").value("B1"))
                .andExpect(jsonPath("$.corrections[0].extraitOriginal").value("si j'aurais"))
                .andExpect(jsonPath("$.corrections[0].proposition").value("si j'avais"))
                .andExpect(jsonPath("$.recommandations.length()").value(2));
        ArgumentCaptor<Object> sent = ArgumentCaptor.forClass(Object.class);
        verify(rabbitTemplate, times(1)).convertAndSend(eq("oral.events"), eq("feedback.generated"), sent.capture());
        assertThat(((OralEvent) sent.getValue()).getPayload().get("scoresParCritere")).isEqualTo(Map.of("FLUIDITE", 12.0, "GRAMMAIRE", 13.5));
    }

    @Test
    void sansTranscriptionSeuleLaVoixEstNotee() throws Exception {
        when(recordingClient.getAnalysis(51L)).thenReturn(analyse(16, 14));
        when(recordingClient.getTranscription(51L)).thenThrow(new ResourceNotFoundException("aucune"));
        consumer.onRecordingAnalysed(OralEvent.of("recording.analysed", "recording-service", 5L, Map.of("recordingId", 51)));
        mockMvc.perform(get("/api/recordings/51/feedback").with(TestTokens.user()))
                .andExpect(jsonPath("$.scoresCriteres.length()").value(2))
                .andExpect(jsonPath("$.scoreGlobal").value(15.1));
    }

    @Test
    void recordingServiceArreteFaitRejouerLeMessage() {
        when(recordingClient.getAnalysis(52L)).thenThrow(new ServiceIndisponibleException("arrêté"));
        assertThatThrownBy(() -> consumer.onRecordingAnalysed(OralEvent.of("recording.analysed", "recording-service", 5L, Map.of("recordingId", 52))))
                .isInstanceOf(ServiceIndisponibleException.class);
    }

    @Test
    void creerPuisModifierConserveNotesEtCorrections() throws Exception {
        String location = mockMvc.perform(post("/api/feedbacks").with(TestTokens.admin()).contentType(MediaType.APPLICATION_JSON).content("""
                        {"userId":5,"recordingId":60,"exerciseId":1,"scoreGlobal":13,"niveauEstime":"B1",
                         "scoresCriteres":[{"critere":"FLUIDITE","score":13},{"critere":"LEXIQUE","score":13}],
                         "corrections":[{"type":"LEXIQUE","extraitOriginal":"choses","proposition":"aspects"}],
                         "recommandations":[{"description":"Relire","priorite":1}]}"""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.scoresCriteres.length()").value(2))
                .andExpect(jsonPath("$.corrections.length()").value(1))
                .andExpect(jsonPath("$.recommandations.length()").value(1))
                .andReturn().getResponse().getHeader("Location");
        mockMvc.perform(put(location).with(TestTokens.admin()).contentType(MediaType.APPLICATION_JSON).content("{\"userId\":5,\"recordingId\":60}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.scoreGlobal").value(13.0))
                .andExpect(jsonPath("$.exerciseId").value(1))
                .andExpect(jsonPath("$.scoresCriteres.length()").value(2))
                .andExpect(jsonPath("$.corrections.length()").value(1));
        mockMvc.perform(put(location + "/adjust").param("formateurId", "2").with(TestTokens.admin()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"scoresCriteres\":[{\"critere\":\"FLUIDITE\",\"score\":17}]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("AJUSTE"))
                .andExpect(jsonPath("$.scoreGlobal").value(15.0))
                .andExpect(jsonPath("$.niveauEstime").value("B2"));
        verify(rabbitTemplate).convertAndSend(eq("oral.events"), eq("feedback.validated"), any(Object.class));
    }

    @Test
    void leContexteResteLisibleSiUnServiceEstArrete() throws Exception {
        when(recordingClient.getTranscription(1L)).thenThrow(new ServiceIndisponibleException("arrêté"));
        mockMvc.perform(get("/api/feedbacks/1/context").with(TestTokens.user()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.donneesPartielles").value(true))
                .andExpect(jsonPath("$.feedback.id").value(1));
    }

    private AnalyseVocaleDto analyse(double fluidite, double intonation) {
        AnalyseVocaleDto a = new AnalyseVocaleDto();
        a.setScoreFluidite(fluidite);
        a.setScoreIntonation(intonation);
        return a;
    }

    private TranscriptionDto transcription(String texte) {
        TranscriptionDto t = new TranscriptionDto();
        t.setTexte(texte);
        t.setLangue("fr");
        return t;
    }

    private ExerciceDto exercice() {
        ExerciceDto e = new ExerciceDto();
        e.setId(1L);
        e.setGrille(new GrilleEvaluationDto());
        e.getGrille().setId(9L);
        return e;
    }

    private GrilleEvaluationDto grille(String a, double pa, String b, double pb) {
        CritereEvaluationDto ca = new CritereEvaluationDto();
        ca.setCode(a);
        ca.setPonderation(pa);
        CritereEvaluationDto cb = new CritereEvaluationDto();
        cb.setCode(b);
        cb.setPonderation(pb);
        GrilleEvaluationDto g = new GrilleEvaluationDto();
        g.setCriteres(List.of(ca, cb));
        return g;
    }
}
