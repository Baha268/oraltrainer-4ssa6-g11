package com.oraltrainer.userservice.dto;

import com.oraltrainer.userservice.entity.StatutCompte;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

/**
 * DTO représentant un profil utilisateur.
 */
public class UtilisateurDto {

    private Long id;
    private String keycloakId;
    private String nom;
    private String prenom;
    private String email;
    private StatutCompte statut;
    private LocalDateTime dateCreation;
    private Set<RoleDto> roles = new HashSet<>();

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

    public StatutCompte getStatut() { return statut; }
    public void setStatut(StatutCompte statut) { this.statut = statut; }

    public LocalDateTime getDateCreation() { return dateCreation; }
    public void setDateCreation(LocalDateTime dateCreation) { this.dateCreation = dateCreation; }

    public Set<RoleDto> getRoles() { return roles; }
    public void setRoles(Set<RoleDto> roles) { this.roles = roles; }
}
