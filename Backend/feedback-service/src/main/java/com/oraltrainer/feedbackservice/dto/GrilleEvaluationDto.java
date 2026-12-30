package com.oraltrainer.feedbackservice.dto;

import java.util.ArrayList;
import java.util.List;

/**
 * DTO représentant une grille d'évaluation CECRL récupérée depuis content-service.
 */
public class GrilleEvaluationDto {

    private Long id;
    private String nom;
    private String niveau;
    private List<CritereEvaluationDto> criteres = new ArrayList<>();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }

    public String getNiveau() { return niveau; }
    public void setNiveau(String niveau) { this.niveau = niveau; }

    public List<CritereEvaluationDto> getCriteres() { return criteres; }
    public void setCriteres(List<CritereEvaluationDto> criteres) { this.criteres = criteres; }

    /** Vrai lorsque content-service n'a pas répondu (fallback OpenFeign). */
    private boolean indisponible;

    public boolean isIndisponible() { return indisponible; }
    public void setIndisponible(boolean indisponible) { this.indisponible = indisponible; }
}
