package com.oraltrainer.recordingservice.entity;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

/**
 * Enregistrement audio d'un apprenant (entraînement sur exercice ou étape d'examen blanc).
 */
@Entity
public class Enregistrement {

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    private Long userId;

    private Long exerciseId;

    private Long simulationId;

    private Long etapeId;

    private String audioRef;

    private int dureeSec;

    private String format = "wav";

    @NotNull
    @Enumerated(EnumType.STRING)
    private StatutTraitement statut = StatutTraitement.RECU;

    private int nbTentatives = 0;

    @Column(length = 1000)
    private String derniereErreur;

    private LocalDateTime dateCreation = LocalDateTime.now();

    @OneToOne(mappedBy = "enregistrement", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private Transcription transcription;

    @OneToOne(mappedBy = "enregistrement", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private AnalyseVocale analyseVocale;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public Long getExerciseId() { return exerciseId; }
    public void setExerciseId(Long exerciseId) { this.exerciseId = exerciseId; }

    public Long getSimulationId() { return simulationId; }
    public void setSimulationId(Long simulationId) { this.simulationId = simulationId; }

    public Long getEtapeId() { return etapeId; }
    public void setEtapeId(Long etapeId) { this.etapeId = etapeId; }

    public String getAudioRef() { return audioRef; }
    public void setAudioRef(String audioRef) { this.audioRef = audioRef; }

    public int getDureeSec() { return dureeSec; }
    public void setDureeSec(int dureeSec) { this.dureeSec = dureeSec; }

    public String getFormat() { return format; }
    public void setFormat(String format) { this.format = format; }

    public StatutTraitement getStatut() { return statut; }
    public void setStatut(StatutTraitement statut) { this.statut = statut; }

    public int getNbTentatives() { return nbTentatives; }
    public void setNbTentatives(int nbTentatives) { this.nbTentatives = nbTentatives; }

    public String getDerniereErreur() { return derniereErreur; }
    public void setDerniereErreur(String derniereErreur) { this.derniereErreur = derniereErreur; }

    public LocalDateTime getDateCreation() { return dateCreation; }
    public void setDateCreation(LocalDateTime dateCreation) { this.dateCreation = dateCreation; }

    public Transcription getTranscription() { return transcription; }
    public void setTranscription(Transcription transcription) {
        this.transcription = transcription;
        if (transcription != null) {
            transcription.setEnregistrement(this);
        }
    }

    public AnalyseVocale getAnalyseVocale() { return analyseVocale; }
    public void setAnalyseVocale(AnalyseVocale analyseVocale) {
        this.analyseVocale = analyseVocale;
        if (analyseVocale != null) {
            analyseVocale.setEnregistrement(this);
        }
    }
}
