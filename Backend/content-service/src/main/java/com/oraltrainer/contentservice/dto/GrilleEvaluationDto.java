package com.oraltrainer.contentservice.dto;

import com.oraltrainer.contentservice.entity.NiveauCECRL;

import java.util.ArrayList;
import java.util.List;

/**
 * DTO représentant une grille d'évaluation CECRL.
 */
public class GrilleEvaluationDto {

    private Long id;
    private String nom;
    private NiveauCECRL niveau;
    private List<CritereEvaluationDto> criteres = new ArrayList<>();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }

    public NiveauCECRL getNiveau() { return niveau; }
    public void setNiveau(NiveauCECRL niveau) { this.niveau = niveau; }

    public List<CritereEvaluationDto> getCriteres() { return criteres; }
    public void setCriteres(List<CritereEvaluationDto> criteres) { this.criteres = criteres; }
}
