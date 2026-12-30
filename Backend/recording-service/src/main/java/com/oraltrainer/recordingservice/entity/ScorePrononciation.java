package com.oraltrainer.recordingservice.entity;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

/**
 * Score global et détail par mot de la prononciation.
 */
@Entity
public class ScorePrononciation {

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @DecimalMin("0")
    @DecimalMax("20")
    private double scoreGlobal;

    @Column(length = 4000)
    private String detailsParMot;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "analyse_vocale_id")
    @JsonIgnore
    private AnalyseVocale analyseVocale;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public double getScoreGlobal() { return scoreGlobal; }
    public void setScoreGlobal(double scoreGlobal) { this.scoreGlobal = scoreGlobal; }

    public String getDetailsParMot() { return detailsParMot; }
    public void setDetailsParMot(String detailsParMot) { this.detailsParMot = detailsParMot; }

    public AnalyseVocale getAnalyseVocale() { return analyseVocale; }
    public void setAnalyseVocale(AnalyseVocale analyseVocale) { this.analyseVocale = analyseVocale; }
}
