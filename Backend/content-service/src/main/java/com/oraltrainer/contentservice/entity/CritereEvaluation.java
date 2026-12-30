package com.oraltrainer.contentservice.entity;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;

/**
 * Critère pondéré appartenant à une grille d'évaluation CECRL.
 */
@Entity
public class CritereEvaluation {

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @Enumerated(EnumType.STRING)
    private CodeCritere code;

    private String description;

    private double ponderation;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "grille_id")
    @JsonIgnore
    private GrilleEvaluation grille;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public CodeCritere getCode() { return code; }
    public void setCode(CodeCritere code) { this.code = code; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public double getPonderation() { return ponderation; }
    public void setPonderation(double ponderation) { this.ponderation = ponderation; }

    public GrilleEvaluation getGrille() { return grille; }
    public void setGrille(GrilleEvaluation grille) { this.grille = grille; }
}
