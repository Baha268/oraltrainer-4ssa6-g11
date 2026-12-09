package com.oraltrainer.simulationservice.dto;

import com.oraltrainer.simulationservice.entity.Simulation;

/**
 * DTO agrégeant une simulation avec son sujet et sa certification issus de content-service.
 */
public class SimulationDetailDto {

    private Simulation simulation;
    private SujetOralDto sujet;
    private CertificationDto certification;

    public SimulationDetailDto() {}

    public SimulationDetailDto(Simulation simulation, SujetOralDto sujet, CertificationDto certification) {
        this.simulation = simulation;
        this.sujet = sujet;
        this.certification = certification;
    }

    public Simulation getSimulation() { return simulation; }
    public void setSimulation(Simulation simulation) { this.simulation = simulation; }

    public SujetOralDto getSujet() { return sujet; }
    public void setSujet(SujetOralDto sujet) { this.sujet = sujet; }

    public CertificationDto getCertification() { return certification; }
    public void setCertification(CertificationDto certification) { this.certification = certification; }
}
