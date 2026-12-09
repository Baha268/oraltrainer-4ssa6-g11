package com.oraltrainer.feedbackservice.dto;

/**
 * DTO représentant la transcription récupérée depuis recording-service.
 */
public class TranscriptionDto {

    private Long id;
    private String texte;
    private String langue;
    private String moteur;
    private double confiance;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTexte() { return texte; }
    public void setTexte(String texte) { this.texte = texte; }

    public String getLangue() { return langue; }
    public void setLangue(String langue) { this.langue = langue; }

    public String getMoteur() { return moteur; }
    public void setMoteur(String moteur) { this.moteur = moteur; }

    public double getConfiance() { return confiance; }
    public void setConfiance(double confiance) { this.confiance = confiance; }
}
