package com.oraltrainer.simulationservice.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * Note globale estimée et détail par critère CECRL calculés à la fin d'un examen blanc.
 */
@Entity
public class NoteEstimee {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private double scoreGlobal;

    @Enumerated(EnumType.STRING)
    private NiveauCECRL niveauEstime;

    @Column(length = 2000)
    private String detailParCritere;

    private LocalDateTime dateCalcul = LocalDateTime.now();

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "simulation_id")
    @JsonIgnore
    private Simulation simulation;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public double getScoreGlobal() { return scoreGlobal; }
    public void setScoreGlobal(double scoreGlobal) { this.scoreGlobal = scoreGlobal; }

    public NiveauCECRL getNiveauEstime() { return niveauEstime; }
    public void setNiveauEstime(NiveauCECRL niveauEstime) { this.niveauEstime = niveauEstime; }

    public String getDetailParCritere() { return detailParCritere; }
    public void setDetailParCritere(String detailParCritere) { this.detailParCritere = detailParCritere; }

    public LocalDateTime getDateCalcul() { return dateCalcul; }
    public void setDateCalcul(LocalDateTime dateCalcul) { this.dateCalcul = dateCalcul; }

    public Simulation getSimulation() { return simulation; }
    public void setSimulation(Simulation simulation) { this.simulation = simulation; }
}
