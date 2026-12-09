package com.oraltrainer.feedbackservice.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;

/**
 * Score attribué à un critère CECRL dans un feedback (avec ajustement formateur éventuel).
 */
@Entity
public class ScoreCritere {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @Enumerated(EnumType.STRING)
    private CodeCritere critere;

    private double score;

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

    public Double getScoreAjuste() { return scoreAjuste; }
    public void setScoreAjuste(Double scoreAjuste) { this.scoreAjuste = scoreAjuste; }

    public String getCommentaire() { return commentaire; }
    public void setCommentaire(String commentaire) { this.commentaire = commentaire; }

    public Feedback getFeedback() { return feedback; }
    public void setFeedback(Feedback feedback) { this.feedback = feedback; }
}
