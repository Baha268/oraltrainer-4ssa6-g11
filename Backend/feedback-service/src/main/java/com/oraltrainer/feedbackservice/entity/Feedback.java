package com.oraltrainer.feedbackservice.entity;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import org.hibernate.annotations.Fetch;
import org.hibernate.annotations.FetchMode;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Retour pédagogique complet associé de manière unique à un enregistrement.
 */
@Entity
public class Feedback {

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    private Long userId;

    @NotNull
    @Column(unique = true, nullable = false)
    private Long recordingId;

    private Long exerciseId;

    private Long simulationId;

    /** Étape de l'examen blanc, transmise à simulation-service dans feedback.generated. */
    private Long etapeId;

    @DecimalMin("0")
    @DecimalMax("20")
    private double scoreGlobal;

    @NotNull
    @Enumerated(EnumType.STRING)
    private NiveauCECRL niveauEstime = NiveauCECRL.B1;

    @NotNull
    @Enumerated(EnumType.STRING)
    private StatutFeedback statut = StatutFeedback.GENERE;

    private LocalDateTime dateGeneration = LocalDateTime.now();

    private LocalDateTime dateValidation;

    private Long validePar;

    @OneToMany(mappedBy = "feedback", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @Fetch(FetchMode.SUBSELECT)
    @Valid
    private List<ScoreCritere> scoresCriteres = new ArrayList<>();

    @OneToMany(mappedBy = "feedback", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @Fetch(FetchMode.SUBSELECT)
    @Valid
    private List<Correction> corrections = new ArrayList<>();

    @OneToMany(mappedBy = "feedback", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @Fetch(FetchMode.SUBSELECT)
    @Valid
    private List<Recommandation> recommandations = new ArrayList<>();

    public void addScoreCritere(ScoreCritere score) {
        score.setFeedback(this);
        scoresCriteres.add(score);
    }

    public void addCorrection(Correction correction) {
        correction.setFeedback(this);
        corrections.add(correction);
    }

    public void addRecommandation(Recommandation recommandation) {
        recommandation.setFeedback(this);
        recommandations.add(recommandation);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public Long getRecordingId() { return recordingId; }
    public void setRecordingId(Long recordingId) { this.recordingId = recordingId; }

    public Long getExerciseId() { return exerciseId; }
    public void setExerciseId(Long exerciseId) { this.exerciseId = exerciseId; }

    public Long getSimulationId() { return simulationId; }
    public void setSimulationId(Long simulationId) { this.simulationId = simulationId; }

    public Long getEtapeId() { return etapeId; }
    public void setEtapeId(Long etapeId) { this.etapeId = etapeId; }

    public double getScoreGlobal() { return scoreGlobal; }
    public void setScoreGlobal(double scoreGlobal) { this.scoreGlobal = scoreGlobal; }

    public NiveauCECRL getNiveauEstime() { return niveauEstime; }
    public void setNiveauEstime(NiveauCECRL niveauEstime) { this.niveauEstime = niveauEstime; }

    public StatutFeedback getStatut() { return statut; }
    public void setStatut(StatutFeedback statut) { this.statut = statut; }

    public LocalDateTime getDateGeneration() { return dateGeneration; }
    public void setDateGeneration(LocalDateTime dateGeneration) { this.dateGeneration = dateGeneration; }

    public LocalDateTime getDateValidation() { return dateValidation; }
    public void setDateValidation(LocalDateTime dateValidation) { this.dateValidation = dateValidation; }

    public Long getValidePar() { return validePar; }
    public void setValidePar(Long validePar) { this.validePar = validePar; }

    public List<ScoreCritere> getScoresCriteres() { return scoresCriteres; }
    public void setScoresCriteres(List<ScoreCritere> scoresCriteres) {
        // Copie avant clear() : la liste reçue peut être celle de l'entité elle-même
        List<ScoreCritere> copie = scoresCriteres != null ? new ArrayList<>(scoresCriteres) : new ArrayList<>();
        this.scoresCriteres.clear();
        copie.forEach(this::addScoreCritere);
    }

    public List<Correction> getCorrections() { return corrections; }
    public void setCorrections(List<Correction> corrections) {
        // Copie avant clear() : la liste reçue peut être celle de l'entité elle-même
        List<Correction> copie = corrections != null ? new ArrayList<>(corrections) : new ArrayList<>();
        this.corrections.clear();
        copie.forEach(this::addCorrection);
    }

    public List<Recommandation> getRecommandations() { return recommandations; }
    public void setRecommandations(List<Recommandation> recommandations) {
        // Copie avant clear() : la liste reçue peut être celle de l'entité elle-même
        List<Recommandation> copie = recommandations != null ? new ArrayList<>(recommandations) : new ArrayList<>();
        this.recommandations.clear();
        copie.forEach(this::addRecommandation);
    }
}
