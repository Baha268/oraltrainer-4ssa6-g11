package com.oraltrainer.feedbackservice.entity;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;

/**
 * Score attribué à un critère CECRL dans un feedback (avec ajustement formateur éventuel).
 */
@Entity
public class ScoreCritere {

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @Enumerated(EnumType.STRING)
    private CodeCritere critere;

    @DecimalMin("0")
    @DecimalMax("20")
    private double score;

    /** Poids du critère dans la grille (en %), conservé pour recalculer la note après ajustement. */
    private Double ponderation;

    @DecimalMin("0")
    @DecimalMax("20")
    private Double scoreAjuste;

    @Column(length = 1000)
    private String commentaire;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "feedback_id")
    @JsonIgnore
    private Feedback feedback;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public CodeCritere getCritere() { return critere; }
    public void setCritere(CodeCritere critere) { this.critere = critere; }

    public double getScore() { return score; }
    public void setScore(double score) { this.score = score; }

    public Double getPonderation() { return ponderation; }
    public void setPonderation(Double ponderation) { this.ponderation = ponderation; }

    /** Note retenue : celle du formateur si elle existe, sinon la note calculée. */
    @JsonIgnore
    public double getScoreRetenu() { return scoreAjuste != null ? scoreAjuste : score; }

    public Double getScoreAjuste() { return scoreAjuste; }
    public void setScoreAjuste(Double scoreAjuste) { this.scoreAjuste = scoreAjuste; }

    public String getCommentaire() { return commentaire; }
    public void setCommentaire(String commentaire) { this.commentaire = commentaire; }

    public Feedback getFeedback() { return feedback; }
    public void setFeedback(Feedback feedback) { this.feedback = feedback; }
}
