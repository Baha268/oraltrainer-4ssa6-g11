package com.oraltrainer.contentservice.dto;

import com.oraltrainer.contentservice.entity.NiveauCECRL;

/**
 * DTO représentant une certification linguistique.
 */
public class CertificationDto {

    private Long id;
    private String code;
    private String libelle;
    private String langue;
    private NiveauCECRL niveauCible;
    private NiveauCECRL niveauMinimalAttestation;
    private int nbEpreuvesRequises;
    private GrilleEvaluationDto grille;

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

    public GrilleEvaluationDto getGrille() { return grille; }
    public void setGrille(GrilleEvaluationDto grille) { this.grille = grille; }
}
