package com.oraltrainer.progressservice.entity;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

/**
 * Point daté d'historique par compétence orale (idempotent grâce à sourceEventId unique).
 */
@Entity
public class HistoriqueScore {

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @Enumerated(EnumType.STRING)
    private Competence competence;

    @DecimalMin("0")
    @DecimalMax("20")
    private double score;

    /** Feedback d'origine : permet de corriger la mesure quand le formateur ajuste la note. */
    private Long feedbackId;

    @NotNull
    @Enumerated(EnumType.STRING)
    private NiveauCECRL niveau;

    @NotNull
    @Enumerated(EnumType.STRING)
    private SourceScore source = SourceScore.EXERCICE;

    @Column(unique = true)
    private String sourceEventId;

    private LocalDateTime dateMesure = LocalDateTime.now();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "progression_id")
    @JsonIgnore
    private Progression progression;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Competence getCompetence() { return competence; }
    public void setCompetence(Competence competence) { this.competence = competence; }

    public double getScore() { return score; }
    public void setScore(double score) { this.score = score; }

    public Long getFeedbackId() { return feedbackId; }
    public void setFeedbackId(Long feedbackId) { this.feedbackId = feedbackId; }

    public NiveauCECRL getNiveau() { return niveau; }
    public void setNiveau(NiveauCECRL niveau) { this.niveau = niveau; }

    public SourceScore getSource() { return source; }
    public void setSource(SourceScore source) { this.source = source; }

    public String getSourceEventId() { return sourceEventId; }
    public void setSourceEventId(String sourceEventId) { this.sourceEventId = sourceEventId; }

    public LocalDateTime getDateMesure() { return dateMesure; }
    public void setDateMesure(LocalDateTime dateMesure) { this.dateMesure = dateMesure; }

    public Progression getProgression() { return progression; }
    public void setProgression(Progression progression) { this.progression = progression; }
}
