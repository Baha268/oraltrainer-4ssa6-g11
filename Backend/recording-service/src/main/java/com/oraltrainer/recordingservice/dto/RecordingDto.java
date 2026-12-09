package com.oraltrainer.recordingservice.dto;

import com.oraltrainer.recordingservice.entity.StatutTraitement;

import java.time.LocalDateTime;

/**
 * DTO de synthèse d'un enregistrement audio.
 */
public class RecordingDto {

    private Long id;
    private Long userId;
    private Long exerciseId;
    private Long simulationId;
    private Long etapeId;
    private String audioRef;
    private int dureeSec;
    private String format;
    private StatutTraitement statut;
    private int nbTentatives;
    private LocalDateTime dateCreation;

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

    public LocalDateTime getDateCreation() { return dateCreation; }
    public void setDateCreation(LocalDateTime dateCreation) { this.dateCreation = dateCreation; }
}
