package com.oraltrainer.userservice.controller;

import com.oraltrainer.userservice.config.TestTokens;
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
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class CurrentUserTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private RabbitTemplate rabbitTemplate;

    @Test
    void lePremierAppelRelieLeCompteAuProfilDeMemeEmail() throws Exception {
        for (int i = 0; i < 2; i++) {
            mockMvc.perform(get("/api/users/me").with(token("kc-1", "sarra.benali@oraltrain.local", true, "user")))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(1))
                    .andExpect(jsonPath("$.keycloakId").value("kc-1"));
        }
        verify(rabbitTemplate, never()).convertAndSend(any(String.class), any(String.class), any(Object.class));
    }

    @Test
    void unEmailNonVerifieNePrendPasUnProfilExistant() throws Exception {
        mockMvc.perform(get("/api/users/me").with(token("kc-2", "rim.douss@oraltrain.local", false, "user")))
                .andExpect(status().isConflict());
    }

    @Test
    void unNouveauCompteCreeUnProfilEtPublieUserRegistered() throws Exception {
        mockMvc.perform(get("/api/users/me").with(token("kc-3", "nouveau@oraltrain.tn", true, "user")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("nouveau@oraltrain.tn"))
                .andExpect(jsonPath("$.roles[0].code").value("APPRENANT"));
        verify(rabbitTemplate).convertAndSend(eq("oral.events"), eq("user.registered"), any(Object.class));
    }

    @Test
    void modifierSansRoleNiStatutLesConserve() throws Exception {
        mockMvc.perform(put("/api/users/3").with(TestTokens.admin()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nom\":\"Cherif\",\"prenom\":\"Beha\",\"email\":\"baha@oraltrain.tn\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roles.length()").value(2))
                .andExpect(jsonPath("$.keycloakId").value("kc-admin-001"));
    }

    private RequestPostProcessor token(String subject, String email, boolean verified, String role) {
        return jwt().jwt(j -> j.subject(subject).claim("email", email).claim("email_verified", verified)
                .claim("given_name", "Prénom").claim("family_name", "Nom")
                .claim("realm_access", Map.of("roles", List.of(role))));
    }
}
