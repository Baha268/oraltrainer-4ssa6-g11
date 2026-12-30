package com.oraltrainer.progressservice.dto;

import java.util.ArrayList;
import java.util.List;

/**
 * DTO représentant une recommandation d'exercices basée sur une compétence faible.
 */
public class RecommendationDto {

    private String competenceFaible;
    private double scoreActuel;
    private String tagSuggere;
    private String niveau;
    private List<ExerciceDto> exercicesRecommandes = new ArrayList<>();

    public RecommendationDto() {}

    public RecommendationDto(
            String competenceFaible,
            double scoreActuel,
            String tagSuggere,
            String niveau,
            List<ExerciceDto> exercicesRecommandes
    ) {
        this.competenceFaible = competenceFaible;
        this.scoreActuel = scoreActuel;
        this.tagSuggere = tagSuggere;
        this.niveau = niveau;
        this.exercicesRecommandes = exercicesRecommandes;
    }

    public String getCompetenceFaible() { return competenceFaible; }
    public void setCompetenceFaible(String competenceFaible) { this.competenceFaible = competenceFaible; }

    public double getScoreActuel() { return scoreActuel; }
    public void setScoreActuel(double scoreActuel) { this.scoreActuel = scoreActuel; }

    public String getTagSuggere() { return tagSuggere; }
    public void setTagSuggere(String tagSuggere) { this.tagSuggere = tagSuggere; }

    public String getNiveau() { return niveau; }
    public void setNiveau(String niveau) { this.niveau = niveau; }

    public List<ExerciceDto> getExercicesRecommandes() { return exercicesRecommandes; }
    public void setExercicesRecommandes(List<ExerciceDto> exercicesRecommandes) { this.exercicesRecommandes = exercicesRecommandes; }
}
