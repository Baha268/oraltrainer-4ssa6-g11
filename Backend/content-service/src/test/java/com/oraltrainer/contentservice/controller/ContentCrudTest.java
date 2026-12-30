package com.oraltrainer.contentservice.controller;

import com.oraltrainer.contentservice.config.TestTokens;
import com.oraltrainer.contentservice.dto.OralEvent;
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
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ContentCrudTest {

    @Autowired
    private MockMvc mockMvc;
    @MockBean
    private RabbitTemplate rabbitTemplate;

    @Test
    void lesApprenantsSontPrevenusUneSeuleFoisALaPublication() throws Exception {
        String exercice = mockMvc.perform(post("/api/exercises").with(TestTokens.admin()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titre\":\"Débat\",\"type\":\"DIALOGUE\",\"niveau\":\"B1\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getHeader("Location");
        verifyNoInteractions(rabbitTemplate); // un brouillon ne s'annonce pas

        mockMvc.perform(put(exercice + "/publish").with(TestTokens.admin())).andExpect(status().isOk());
        ArgumentCaptor<OralEvent> event = ArgumentCaptor.forClass(OralEvent.class);
        verify(rabbitTemplate).convertAndSend(eq("oral.events"), eq("exercise.published"), event.capture());
        assertThat(event.getValue().getPayload()).containsEntry("titre", "Débat").containsEntry("niveau", "B1");

        // Publier à nouveau, modifier ou archiver n'envoie rien de plus
        mockMvc.perform(put(exercice + "/publish").with(TestTokens.admin())).andExpect(status().isOk());
        mockMvc.perform(put(exercice).with(TestTokens.admin()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"titre\":\"Débat 2\",\"type\":\"DIALOGUE\",\"niveau\":\"B1\"}")).andExpect(status().isOk());
        mockMvc.perform(put(exercice + "/archive").with(TestTokens.admin())).andExpect(status().isOk());
        verifyNoMoreInteractions(rabbitTemplate);
    }

    @Test
    void unSujetEstAnnonceSeulementSIlAUneCertification() throws Exception {
        for (String certification : new String[] {"", ",\"certification\":{\"id\":1}"}) {
            mockMvc.perform(post("/api/subjects").with(TestTokens.admin()).contentType(MediaType.APPLICATION_JSON)
                    .content("{\"titre\":\"Voyages\",\"statut\":\"PUBLIE\"" + certification + "}")).andExpect(status().isCreated());
        }
        verify(rabbitTemplate, times(1)).convertAndSend(eq("oral.events"), eq("subject.published"), any(Object.class));
    }

    @Test
    void laGrilleCreeeGardeSesCriteresEtLocation() throws Exception {
        mockMvc.perform(post("/api/rubrics").with(TestTokens.admin()).contentType(MediaType.APPLICATION_JSON).content("""
                        {"id":1,"nom":"Grille C1","niveau":"C1","criteres":[
                          {"id":1,"code":"FLUIDITE","ponderation":60},{"code":"LEXIQUE","ponderation":40}]}"""))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", matchesPattern("http://localhost/api/rubrics/\\d+")))
                .andExpect(jsonPath("$.id").value(not(1)))
                .andExpect(jsonPath("$.criteres.length()").value(2));
        // La grille n° 1 existante n'a pas été écrasée par l'id envoyé
        mockMvc.perform(get("/api/rubrics/1").with(TestTokens.user())).andExpect(jsonPath("$.criteres.length()").value(6));
    }

    @Test
    void modifierSansLesChampsFacultatifsNeLesEffacePas() throws Exception {
        mockMvc.perform(put("/api/rubrics/1").with(TestTokens.admin()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nom\":\"Grille CECRL B2\",\"niveau\":\"B2\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.criteres.length()").value(6));
        mockMvc.perform(put("/api/subjects/1").with(TestTokens.admin()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titre\":\"Nouveau titre\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.titre").value("Nouveau titre"))
                .andExpect(jsonPath("$.statut").value("PUBLIE"))
                .andExpect(jsonPath("$.dureePreparationSec").value(300))
                .andExpect(jsonPath("$.consigne").isNotEmpty());
        mockMvc.perform(put("/api/exercises/1").with(TestTokens.admin()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titre\":\"Exercice\",\"type\":\"ARGUMENTATION\",\"niveau\":\"B2\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tags.length()").value(3))
                .andExpect(jsonPath("$.statut").value("PUBLIE"));
        mockMvc.perform(put("/api/certifications/1").with(TestTokens.admin()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"DELF-B2\",\"libelle\":\"DELF\",\"langue\":\"FR\",\"niveauCible\":\"B2\",\"niveauMinimalAttestation\":\"B2\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.grille.id").value(1))
                .andExpect(jsonPath("$.nbEpreuvesRequises").value(2));
    }

    @Test
    void erreursMetier() throws Exception {
        mockMvc.perform(post("/api/rubrics").with(TestTokens.admin()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nom\":\"X\",\"niveau\":\"B1\",\"criteres\":[{\"code\":\"LEXIQUE\",\"ponderation\":30}]}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/certifications").with(TestTokens.admin()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"IELTS-B2\",\"libelle\":\"X\",\"langue\":\"EN\",\"niveauCible\":\"B2\",\"niveauMinimalAttestation\":\"B1\"}"))
                .andExpect(status().isConflict());
        mockMvc.perform(post("/api/subjects").with(TestTokens.admin()).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.detail").value(containsString("titre")));
        // La grille n° 1 est utilisée par des certifications : 409, sans détail SQL
        mockMvc.perform(delete("/api/rubrics/1").with(TestTokens.admin()))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.detail").value(not(containsString("SQL"))));
    }
}
