package com.oraltrainer.progressservice.entity;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

/**
 * Objectif pédagogique fixé par l'apprenant ou le formateur.
 */
@Entity
public class Objectif {

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @Enumerated(EnumType.STRING)
    private NiveauCECRL niveauCible;

    @NotNull
    @Enumerated(EnumType.STRING)
    private Competence competence;

    private LocalDate echeance;

    @DecimalMin("0")
    @DecimalMax("100")
    private double pourcentageAtteint;

    @NotNull
    @Enumerated(EnumType.STRING)
    private StatutObjectif statut = StatutObjectif.EN_COURS;

    @Transient
    private Long userId;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "progression_id")
    @JsonIgnore
    private Progression progression;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public NiveauCECRL getNiveauCible() { return niveauCible; }
    public void setNiveauCible(NiveauCECRL niveauCible) { this.niveauCible = niveauCible; }

    public Competence getCompetence() { return competence; }
    public void setCompetence(Competence competence) { this.competence = competence; }

    public LocalDate getEcheance() { return echeance; }
    public void setEcheance(LocalDate echeance) { this.echeance = echeance; }

    public double getPourcentageAtteint() { return pourcentageAtteint; }
    public void setPourcentageAtteint(double pourcentageAtteint) { this.pourcentageAtteint = pourcentageAtteint; }

    public StatutObjectif getStatut() { return statut; }
    public void setStatut(StatutObjectif statut) { this.statut = statut; }

    public Long getUserId() { return progression != null ? progression.getUserId() : userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public Progression getProgression() { return progression; }
    public void setProgression(Progression progression) { this.progression = progression; }
}
