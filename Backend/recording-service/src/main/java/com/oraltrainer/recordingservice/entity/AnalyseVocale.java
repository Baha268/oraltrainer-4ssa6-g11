package com.oraltrainer.recordingservice.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

/**
 * Métriques prosodiques et acoustiques extraites de la prise de parole.
 */
@Entity
public class AnalyseVocale {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private double debitMotsParMin;
    private int nbPauses;
    private double dureeMoyennePauseSec;
    private double hauteurMoyenneHz;
    private double variationHauteur;
    private double scoreFluidite;
    private double scoreIntonation;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "enregistrement_id")
    @JsonIgnore
    private Enregistrement enregistrement;

    @OneToOne(mappedBy = "analyseVocale", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private ScorePrononciation scorePrononciation;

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

    public Enregistrement getEnregistrement() { return enregistrement; }
    public void setEnregistrement(Enregistrement enregistrement) { this.enregistrement = enregistrement; }

    public ScorePrononciation getScorePrononciation() { return scorePrononciation; }
    public void setScorePrononciation(ScorePrononciation scorePrononciation) {
        this.scorePrononciation = scorePrononciation;
        if (scorePrononciation != null) {
            scorePrononciation.setAnalyseVocale(this);
        }
    }
}
