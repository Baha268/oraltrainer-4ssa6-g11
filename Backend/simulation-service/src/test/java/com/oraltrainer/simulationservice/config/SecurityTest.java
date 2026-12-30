package com.oraltrainer.simulationservice.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class SecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void sansJetonLeServiceRepond401() throws Exception {
        mockMvc.perform(get("/api/simulations"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Authentification requise"));
    }

    @Test
    void jetonInvalideDonne401() throws Exception {
        mockMvc.perform(get("/api/simulations").header("Authorization", "Bearer pas-un-jwt"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void unUtilisateurConsulteMaisNeSupprimePas() throws Exception {
        mockMvc.perform(get("/api/simulations").with(TestTokens.user())).andExpect(status().isOk());
        mockMvc.perform(delete("/api/simulations/999999").with(TestTokens.user()))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void unUtilisateurNeFaitPasUneEcritureReservee() throws Exception {
        mockMvc.perform(post("/api/simulations/1/steps/3/prompts").with(TestTokens.user())
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"question":"Pourquoi ?"}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.title").value("Accès refusé"));
    }

    @Test
    void lAdminObtient404SurUnIdInconnu() throws Exception {
        mockMvc.perform(delete("/api/simulations/999999").with(TestTokens.admin()))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Ressource introuvable"))
                .andExpect(jsonPath("$.detail").isNotEmpty());
    }

    @Test
    void identifiantNonNumeriqueDonne400() throws Exception {
        mockMvc.perform(get("/api/simulations/abc").with(TestTokens.user()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void santeEtInfosPubliques() throws Exception {
        mockMvc.perform(get("/actuator/health")).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("UP"));
        mockMvc.perform(get("/actuator/info")).andExpect(status().isOk())
                .andExpect(jsonPath("$.app.name").value("simulation-service"));
        mockMvc.perform(get("/actuator/metrics")).andExpect(status().isUnauthorized());
    }
}
