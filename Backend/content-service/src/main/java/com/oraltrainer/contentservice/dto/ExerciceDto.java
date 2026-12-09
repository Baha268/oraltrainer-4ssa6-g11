package com.oraltrainer.contentservice.dto;

import com.oraltrainer.contentservice.entity.NiveauCECRL;
import com.oraltrainer.contentservice.entity.StatutPublication;
import com.oraltrainer.contentservice.entity.TypeExercice;

import java.util.ArrayList;
import java.util.List;

/**
 * DTO représentant un exercice d'entraînement oral.
 */
public class ExerciceDto {

    private Long id;
    private String titre;
    private String consigne;
    private TypeExercice type;
    private NiveauCECRL niveau;
    private List<String> tags = new ArrayList<>();
    private StatutPublication statut;
    private SujetOralDto sujet;
    private GrilleEvaluationDto grille;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTitre() { return titre; }
    public void setTitre(String titre) { this.titre = titre; }

    public String getConsigne() { return consigne; }
    public void setConsigne(String consigne) { this.consigne = consigne; }

    public TypeExercice getType() { return type; }
    public void setType(TypeExercice type) { this.type = type; }

    public NiveauCECRL getNiveau() { return niveau; }
    public void setNiveau(NiveauCECRL niveau) { this.niveau = niveau; }

    public List<String> getTags() { return tags; }
    public void setTags(List<String> tags) { this.tags = tags; }

    public StatutPublication getStatut() { return statut; }
    public void setStatut(StatutPublication statut) { this.statut = statut; }

    public SujetOralDto getSujet() { return sujet; }
    public void setSujet(SujetOralDto sujet) { this.sujet = sujet; }

    public GrilleEvaluationDto getGrille() { return grille; }
    public void setGrille(GrilleEvaluationDto grille) { this.grille = grille; }
}
