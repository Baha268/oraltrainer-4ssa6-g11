package com.oraltrainer.progressservice.dto;

/**
 * DTO représentant une classe retournée par classroom-service (pour retrouver le formateur).
 */
public class ClasseDto {

    private Long id;
    private String nom;
    private String niveau;
    private String anneeScolaire;
    private Long formateurId;
    private String statut;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }

    public String getNiveau() { return niveau; }
    public void setNiveau(String niveau) { this.niveau = niveau; }

    public String getAnneeScolaire() { return anneeScolaire; }
    public void setAnneeScolaire(String anneeScolaire) { this.anneeScolaire = anneeScolaire; }

    public Long getFormateurId() { return formateurId; }
    public void setFormateurId(Long formateurId) { this.formateurId = formateurId; }

    public String getStatut() { return statut; }
    public void setStatut(String statut) { this.statut = statut; }
}
