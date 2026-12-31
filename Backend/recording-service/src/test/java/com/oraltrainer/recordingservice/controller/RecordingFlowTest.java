package com.oraltrainer.recordingservice.controller;

import com.oraltrainer.recordingservice.config.TestTokens;
import com.oraltrainer.recordingservice.service.AudioAnalyzerTest;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class RecordingFlowTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private RabbitTemplate rabbitTemplate;

    @Test
    void unAudioEnvoyeEstAnalysePuisAnnonceEtReecoutable() throws Exception {
        byte[] wav = AudioAnalyzerTest.voix(4, 190, 30, 0);
        String location = mockMvc.perform(multipart("/api/recordings/upload")
                        .file(new MockMultipartFile("audio", "oral.wav", "audio/wav", wav))
                        .param("userId", "5").param("exerciseId", "1")
                        .param("transcription", "Je pense que le télétravail est utile").param("confiance", "0.9")
                        .with(TestTokens.user()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.statut").value("ANALYSE"))
                .andExpect(jsonPath("$.dureeSec").value(4))
                .andExpect(jsonPath("$.analyseVocale.scoreFluidite").isNumber())
                .andExpect(jsonPath("$.transcription.texte").isNotEmpty())
                .andExpect(jsonPath("$.transcription.moteur").value("navigateur (Web Speech API)"))
                .andReturn().getResponse().getHeader("Location");
        verify(rabbitTemplate).convertAndSend(eq("oral.events"), eq("recording.analysed"), any(Object.class));
        mockMvc.perform(get(location + "/audio").with(TestTokens.user()))
                .andExpect(status().isOk()).andExpect(content().bytes(wav));
    }

    @Test
    void unTexteSansConfianceEstMarqueCommeSaisi() throws Exception {
        mockMvc.perform(multipart("/api/recordings/upload")
                        .file(new MockMultipartFile("audio", "oral.wav", "audio/wav", AudioAnalyzerTest.voix(4, 190, 30, 0)))
                        .param("userId", "5").param("exerciseId", "1").param("transcription", "Texte écrit par l'élève")
                        .with(TestTokens.user()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.transcription.moteur").value("saisie de l'élève"))
                .andExpect(jsonPath("$.analyseVocale.scorePrononciation").isEmpty());
    }

    @Test
    void unAudioSilencieuxDonneUnEchecRejouable() throws Exception {
        String location = mockMvc.perform(multipart("/api/recordings/upload")
                        .file(new MockMultipartFile("audio", "vide.wav", "audio/wav", AudioAnalyzerTest.voix(3, 0, 0, 10)))
                        .param("userId", "5").param("exerciseId", "1").with(TestTokens.user()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.statut").value("ECHEC"))
                .andExpect(jsonPath("$.derniereErreur").isNotEmpty())
                .andReturn().getResponse().getHeader("Location");
        verify(rabbitTemplate).convertAndSend(eq("oral.events"), eq("recording.failed"), any(Object.class));
        for (int i = 1; i <= 3; i++) {
            mockMvc.perform(post(location + "/retry").with(TestTokens.user())).andExpect(status().isOk()).andExpect(jsonPath("$.nbTentatives").value(i));
        }
        mockMvc.perform(post(location + "/retry").with(TestTokens.user())).andExpect(status().isConflict());
    }

    @Test
    void refuseUnFichierQuiNEstPasUnAudio() throws Exception {
        mockMvc.perform(multipart("/api/recordings/upload").file(new MockMultipartFile("audio", "x.html", "text/html", "<b>x</b>".getBytes()))
                .param("userId", "5").param("exerciseId", "1").with(TestTokens.user())).andExpect(status().isBadRequest());
    }

    @Test
    void modifierConserveLErreurLaDureeEtNeRepublieRien() throws Exception {
        mockMvc.perform(put("/api/recordings/2").with(TestTokens.admin()).contentType(MediaType.APPLICATION_JSON).content("{\"userId\":1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("ECHEC"))
                .andExpect(jsonPath("$.dureeSec").value(60))
                .andExpect(jsonPath("$.simulationId").value(1))
                .andExpect(jsonPath("$.derniereErreur").isNotEmpty());
        verify(rabbitTemplate, never()).convertAndSend(any(String.class), any(String.class), any(Object.class));
    }

    @Test
    void uneNoteHorsBaremeEstRefusee() throws Exception {
        mockMvc.perform(put("/api/recordings/1/analysis").with(TestTokens.admin()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"scoreFluidite\":75,\"scoreIntonation\":12}")).andExpect(status().isBadRequest());
    }
}
