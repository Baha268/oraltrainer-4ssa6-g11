package com.oraltrainer.contentservice.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Certification linguistique visée (DELF, TCF, IELTS, TOEFL...).
 */
@Entity
public class Certification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Column(unique = true, nullable = false)
    private String code;

    @NotBlank
    private String libelle;

    @NotBlank
    private String langue;

    @NotNull
    @Enumerated(EnumType.STRING)
    private NiveauCECRL niveauCible;

    @NotNull
    @Enumerated(EnumType.STRING)
    private NiveauCECRL niveauMinimalAttestation;

    @Min(1)
    private int nbEpreuvesRequises = 1;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "grille_id")
    private GrilleEvaluation grille;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getLibelle() { return libelle; }
    public void setLibelle(String libelle) { this.libelle = libelle; }

    public String getLangue() { return langue; }
    public void setLangue(String langue) { this.langue = langue; }

    public NiveauCECRL getNiveauCible() { return niveauCible; }
    public void setNiveauCible(NiveauCECRL niveauCible) { this.niveauCible = niveauCible; }

    public NiveauCECRL getNiveauMinimalAttestation() { return niveauMinimalAttestation; }
    public void setNiveauMinimalAttestation(NiveauCECRL niveauMinimalAttestation) { this.niveauMinimalAttestation = niveauMinimalAttestation; }

    public int getNbEpreuvesRequises() { return nbEpreuvesRequises; }
    public void setNbEpreuvesRequises(int nbEpreuvesRequises) { this.nbEpreuvesRequises = nbEpreuvesRequises; }

    public GrilleEvaluation getGrille() { return grille; }
    public void setGrille(GrilleEvaluation grille) { this.grille = grille; }
}
