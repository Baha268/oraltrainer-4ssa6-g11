package com.oraltrainer.classroomservice.dto;

/**
 * DTO représentant l'agrégat de progression d'un apprenant récupéré depuis progress-service.
 */
public class ProgressSummaryDto {

    private Long userId;
    private String niveauActuel;
    private String tendance;
    private double moyenneScores;
    private int nbAttestations;
    private long nbAlertesOuvertes;

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public String getNiveauActuel() { return niveauActuel; }
    public void setNiveauActuel(String niveauActuel) { this.niveauActuel = niveauActuel; }

    public String getTendance() { return tendance; }
    public void setTendance(String tendance) { this.tendance = tendance; }

    public double getMoyenneScores() { return moyenneScores; }
    public void setMoyenneScores(double moyenneScores) { this.moyenneScores = moyenneScores; }

    public int getNbAttestations() { return nbAttestations; }
    public void setNbAttestations(int nbAttestations) { this.nbAttestations = nbAttestations; }

    public long getNbAlertesOuvertes() { return nbAlertesOuvertes; }
    public void setNbAlertesOuvertes(long nbAlertesOuvertes) { this.nbAlertesOuvertes = nbAlertesOuvertes; }
}
