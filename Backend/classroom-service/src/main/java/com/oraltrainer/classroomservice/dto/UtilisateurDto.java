package com.oraltrainer.classroomservice.dto;

import java.util.ArrayList;
import java.util.List;

/**
 * DTO représentant un utilisateur (formateur ou apprenant) récupéré depuis user-service.
 */
public class UtilisateurDto {

    private Long id;
    private String keycloakId;
    private String nom;
    private String prenom;
    private String email;
    private String statut;
    private List<RoleDto> roles = new ArrayList<>();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getKeycloakId() { return keycloakId; }
    public void setKeycloakId(String keycloakId) { this.keycloakId = keycloakId; }

    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }

    public String getPrenom() { return prenom; }
    public void setPrenom(String prenom) { this.prenom = prenom; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getStatut() { return statut; }
    public void setStatut(String statut) { this.statut = statut; }

    public List<RoleDto> getRoles() { return roles; }
    public void setRoles(List<RoleDto> roles) { this.roles = roles; }

    /** Vrai lorsque user-service n'a pas répondu : seul l'identifiant est connu. */
    private boolean indisponible;

    public boolean isIndisponible() { return indisponible; }
    public void setIndisponible(boolean indisponible) { this.indisponible = indisponible; }

    public static UtilisateurDto indisponible(Long id) {
        UtilisateurDto dto = new UtilisateurDto();
        dto.setId(id);
        dto.setPrenom("Utilisateur");
        dto.setNom("n° " + id);
        dto.setIndisponible(true);
        return dto;
    }
}
