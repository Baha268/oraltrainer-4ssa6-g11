package com.oraltrainer.feedbackservice.entity;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Correction ou reformulation linguistique rattachée à un feedback.
 */
@Entity
public class Correction {

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @Enumerated(EnumType.STRING)
    private TypeCorrection type;

    @NotBlank
    @Column(length = 1000)
    private String extraitOriginal;

    @NotBlank
    @Column(length = 1000)
    private String proposition;

    @Column(length = 1000)
    private String explication;

    private int position;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "feedback_id")
    @JsonIgnore
    private Feedback feedback;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public TypeCorrection getType() { return type; }
    public void setType(TypeCorrection type) { this.type = type; }

    public String getExtraitOriginal() { return extraitOriginal; }
    public void setExtraitOriginal(String extraitOriginal) { this.extraitOriginal = extraitOriginal; }

    public String getProposition() { return proposition; }
    public void setProposition(String proposition) { this.proposition = proposition; }

    public String getExplication() { return explication; }
    public void setExplication(String explication) { this.explication = explication; }

    public int getPosition() { return position; }
    public void setPosition(int position) { this.position = position; }

    public Feedback getFeedback() { return feedback; }
    public void setFeedback(Feedback feedback) { this.feedback = feedback; }
}
