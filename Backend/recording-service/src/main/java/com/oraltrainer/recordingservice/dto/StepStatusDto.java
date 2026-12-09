package com.oraltrainer.recordingservice.dto;

/**
 * DTO retourné par simulation-service pour vérifier si une étape accepte un enregistrement audio.
 */
public class StepStatusDto {

    private Long simulationId;
    private String simulationStatut;
    private Long stepId;
    private String type;
    private String statut;
    private boolean recordingAllowed;

    public Long getSimulationId() { return simulationId; }
    public void setSimulationId(Long simulationId) { this.simulationId = simulationId; }

    public String getSimulationStatut() { return simulationStatut; }
    public void setSimulationStatut(String simulationStatut) { this.simulationStatut = simulationStatut; }

    public Long getStepId() { return stepId; }
    public void setStepId(Long stepId) { this.stepId = stepId; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getStatut() { return statut; }
    public void setStatut(String statut) { this.statut = statut; }

    public boolean isRecordingAllowed() { return recordingAllowed; }
    public void setRecordingAllowed(boolean recordingAllowed) { this.recordingAllowed = recordingAllowed; }
}
