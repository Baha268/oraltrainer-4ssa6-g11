package com.oraltrainer.simulationservice.entity;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import org.hibernate.annotations.Fetch;
import org.hibernate.annotations.FetchMode;

import java.util.ArrayList;
import java.util.List;

/**
 * Étape ordonnée d'une simulation : PREPARATION, MONOLOGUE ou INTERACTION.
 */
@Entity
public class EtapeSimulation {

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @Enumerated(EnumType.STRING)
    private TypeEtape type;

    private int ordre;

    private int dureeMaxSec;

    @NotNull
    @Enumerated(EnumType.STRING)
    private StatutEtape statut = StatutEtape.EN_ATTENTE;

    private Long recordingId;

    /** Note /20 du feedback reçu par RabbitMQ pour l'enregistrement de cette étape. */
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Double scoreFeedback;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "simulation_id")
    @JsonIgnore
    private Simulation simulation;

    @OneToMany(mappedBy = "etape", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @Fetch(FetchMode.SUBSELECT)
    @OrderBy("ordre ASC")
    private List<RelanceExaminateur> relances = new ArrayList<>();

    public void addRelance(RelanceExaminateur relance) {
        relance.setEtape(this);
        relances.add(relance);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public TypeEtape getType() { return type; }
    public void setType(TypeEtape type) { this.type = type; }

    public int getOrdre() { return ordre; }
    public void setOrdre(int ordre) { this.ordre = ordre; }

    public int getDureeMaxSec() { return dureeMaxSec; }
    public void setDureeMaxSec(int dureeMaxSec) { this.dureeMaxSec = dureeMaxSec; }

    public StatutEtape getStatut() { return statut; }
    public void setStatut(StatutEtape statut) { this.statut = statut; }

    public Long getRecordingId() { return recordingId; }
    public void setRecordingId(Long recordingId) { this.recordingId = recordingId; }

    public Double getScoreFeedback() { return scoreFeedback; }
    public void setScoreFeedback(Double scoreFeedback) { this.scoreFeedback = scoreFeedback; }
    public Simulation getSimulation() { return simulation; }
    public void setSimulation(Simulation simulation) { this.simulation = simulation; }

    public List<RelanceExaminateur> getRelances() { return relances; }
    public void setRelances(List<RelanceExaminateur> relances) {
        // Copie avant clear() : la liste reçue peut être celle de l'entité elle-même
        List<RelanceExaminateur> copie = relances != null ? new ArrayList<>(relances) : new ArrayList<>();
        this.relances.clear();
        copie.forEach(this::addRelance);
    }
}
