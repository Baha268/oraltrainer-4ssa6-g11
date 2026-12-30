package com.oraltrainer.feedbackservice.dto;

/**
 * DTO représentant le score de prononciation par mot récupéré depuis recording-service.
 */
public class ScorePrononciationDto {

    private Long id;
    private double scoreGlobal;
    private String detailsParMot;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public double getScoreGlobal() { return scoreGlobal; }
    public void setScoreGlobal(double scoreGlobal) { this.scoreGlobal = scoreGlobal; }

    public String getDetailsParMot() { return detailsParMot; }
    public void setDetailsParMot(String detailsParMot) { this.detailsParMot = detailsParMot; }
}
