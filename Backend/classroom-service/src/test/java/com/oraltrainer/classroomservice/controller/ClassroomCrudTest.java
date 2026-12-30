package com.oraltrainer.classroomservice.controller;

import com.oraltrainer.classroomservice.clientfeign.ContentClient;
import com.oraltrainer.classroomservice.clientfeign.ProgressClient;
import com.oraltrainer.classroomservice.clientfeign.UserClient;
import com.oraltrainer.classroomservice.config.TestTokens;
import com.oraltrainer.classroomservice.dto.OralEvent;
import com.oraltrainer.classroomservice.dto.ProgressSummaryDto;
import com.oraltrainer.classroomservice.dto.UtilisateurDto;
import com.oraltrainer.classroomservice.exception.ServiceIndisponibleException;
import java.util.List;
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
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ClassroomCrudTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private RabbitTemplate rabbitTemplate;
    @MockBean
    private UserClient userClient;
    @MockBean
    private ContentClient contentClient;
    @MockBean
    private ProgressClient progressClient;

    @Test
    void laClasseCreeeGardeSesInscriptions() throws Exception {
        mockMvc.perform(post("/api/classes").with(TestTokens.admin()).contentType(MediaType.APPLICATION_JSON).content("""
                        {"nom":"Groupe test","niveau":"B1","formateurId":2,"etablissement":{"id":1},
                         "inscriptions":[{"apprenantId":1},{"apprenantId":4}],
                         "parcours":[{"certificationId":1,"subjectIds":[1]}],
                         "commentaires":[{"formateurId":2,"apprenantId":1,"contenu":"Bienvenue"}]}"""))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.inscriptions.length()").value(2))
                .andExpect(jsonPath("$.parcours.length()").value(1))
                .andExpect(jsonPath("$.commentaires.length()").value(1));
    }

    @Test
    void modifierNeRouvrePasUneClasseFermee() throws Exception {
        mockMvc.perform(put("/api/classes/1/close").with(TestTokens.admin())).andExpect(status().isOk());
        mockMvc.perform(put("/api/classes/1").with(TestTokens.admin()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nom\":\"Prépa B2\",\"niveau\":\"B2\",\"formateurId\":2}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("FERMEE"))
                .andExpect(jsonPath("$.inscriptions.length()").value(1));
        mockMvc.perform(put("/api/classes/1/paths/1").with(TestTokens.admin()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"certificationId\":2}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.subjectIds.length()").value(2))
                .andExpect(jsonPath("$.dateLimite").isNotEmpty());
    }

    @Test
    void parcoursAssigneAnnonceLesApprenants() throws Exception {
        mockMvc.perform(post("/api/classes/1/paths").with(TestTokens.admin()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"certificationId\":1,\"subjectIds\":[1,2]}"))
                .andExpect(status().isCreated());
        ArgumentCaptor<Object> event = ArgumentCaptor.forClass(Object.class);
        verify(rabbitTemplate).convertAndSend(eq("oral.events"), eq("class.path.assigned"), event.capture());
        assertThat(((OralEvent) event.getValue()).getPayload().get("apprenantIds")).isEqualTo(List.of(1L));
        verify(contentClient).getSubjectById(2L);
    }

    @Test
    void unEtablissementAvecDesClassesNeSeSupprimePas() throws Exception {
        mockMvc.perform(delete("/api/establishments/1").with(TestTokens.admin())).andExpect(status().isConflict());
    }

    @Test
    void leTableauDeBordResteDisponibleSansLesAutresServices() throws Exception {
        when(userClient.getUserById(anyLong())).thenAnswer(call -> UtilisateurDto.indisponible(call.getArgument(0)));
        when(progressClient.getProgressSummary(anyList())).thenThrow(new ServiceIndisponibleException("progress-service ne répond pas"));
        mockMvc.perform(get("/api/classes/1/dashboard").with(TestTokens.user()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.donneesPartielles").value(true))
                .andExpect(jsonPath("$.moyenneClasse").value(nullValue()))
                .andExpect(jsonPath("$.nbApprenantsActifs").value(1));
    }

    @Test
    void uneClasseSansNoteNEstPasUnePanneEtLaMoyenneEstArrondie() throws Exception {
        when(userClient.getUserById(anyLong())).thenReturn(new UtilisateurDto());
        when(progressClient.getProgressSummary(anyList())).thenReturn(List.of());
        mockMvc.perform(get("/api/classes/1/dashboard").with(TestTokens.user()))
                .andExpect(jsonPath("$.donneesPartielles").value(false))
                .andExpect(jsonPath("$.moyenneClasse").value(nullValue()));

        ProgressSummaryDto resultat = new ProgressSummaryDto();
        resultat.setMoyenneScores(14.653333333333332);
        when(progressClient.getProgressSummary(anyList())).thenReturn(List.of(resultat));
        mockMvc.perform(get("/api/classes/1/dashboard").with(TestTokens.user()))
                .andExpect(jsonPath("$.moyenneClasse").value(14.7));
    }
}
