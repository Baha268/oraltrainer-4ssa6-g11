package com.oraltrainer.recordingservice.dto;

/**
 * DTO représentant les métriques prosodiques d'analyse vocale.
 */
public class AnalyseVocaleDto {

    private Long id;
    private double debitMotsParMin;
    private int nbPauses;
    private double dureeMoyennePauseSec;
    private double hauteurMoyenneHz;
    private double variationHauteur;
    private double scoreFluidite;
    private double scoreIntonation;
    private ScorePrononciationDto scorePrononciation;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public double getDebitMotsParMin() { return debitMotsParMin; }
    public void setDebitMotsParMin(double debitMotsParMin) { this.debitMotsParMin = debitMotsParMin; }

    public int getNbPauses() { return nbPauses; }
    public void setNbPauses(int nbPauses) { this.nbPauses = nbPauses; }

    public double getDureeMoyennePauseSec() { return dureeMoyennePauseSec; }
    public void setDureeMoyennePauseSec(double dureeMoyennePauseSec) { this.dureeMoyennePauseSec = dureeMoyennePauseSec; }

    public double getHauteurMoyenneHz() { return hauteurMoyenneHz; }
    public void setHauteurMoyenneHz(double hauteurMoyenneHz) { this.hauteurMoyenneHz = hauteurMoyenneHz; }

    public double getVariationHauteur() { return variationHauteur; }
    public void setVariationHauteur(double variationHauteur) { this.variationHauteur = variationHauteur; }

    public double getScoreFluidite() { return scoreFluidite; }
    public void setScoreFluidite(double scoreFluidite) { this.scoreFluidite = scoreFluidite; }

    public double getScoreIntonation() { return scoreIntonation; }
    public void setScoreIntonation(double scoreIntonation) { this.scoreIntonation = scoreIntonation; }

    public ScorePrononciationDto getScorePrononciation() { return scorePrononciation; }
    public void setScorePrononciation(ScorePrononciationDto scorePrononciation) { this.scorePrononciation = scorePrononciation; }
}
