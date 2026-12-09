package com.oraltrainer.simulationservice.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import org.hibernate.annotations.Fetch;
import org.hibernate.annotations.FetchMode;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Examen blanc orchestré en 3 étapes (PREPARATION, MONOLOGUE, INTERACTION).
 */
@Entity
public class Simulation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    private Long userId;

    @NotNull
    private Long certificationId;

    @NotNull
    private Long subjectId;

    @NotNull
    @Enumerated(EnumType.STRING)
    private StatutSimulation statut = StatutSimulation.CREEE;

    private LocalDateTime dateDebut;

    private LocalDateTime dateFin;

    @OneToMany(mappedBy = "simulation", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @Fetch(FetchMode.SUBSELECT)
    @OrderBy("ordre ASC")
    private List<EtapeSimulation> etapes = new ArrayList<>();

    @OneToOne(mappedBy = "simulation", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private NoteEstimee noteEstimee;

    public void addEtape(EtapeSimulation etape) {
        etape.setSimulation(this);
        etapes.add(etape);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public Long getCertificationId() { return certificationId; }
    public void setCertificationId(Long certificationId) { this.certificationId = certificationId; }

    public Long getSubjectId() { return subjectId; }
    public void setSubjectId(Long subjectId) { this.subjectId = subjectId; }

    public StatutSimulation getStatut() { return statut; }
    public void setStatut(StatutSimulation statut) { this.statut = statut; }

    public LocalDateTime getDateDebut() { return dateDebut; }
    public void setDateDebut(LocalDateTime dateDebut) { this.dateDebut = dateDebut; }

    public LocalDateTime getDateFin() { return dateFin; }
    public void setDateFin(LocalDateTime dateFin) { this.dateFin = dateFin; }

    public List<EtapeSimulation> getEtapes() { return etapes; }
    public void setEtapes(List<EtapeSimulation> etapes) {
        this.etapes.clear();
        if (etapes != null) {
            etapes.forEach(this::addEtape);
        }
    }

    public NoteEstimee getNoteEstimee() { return noteEstimee; }
    public void setNoteEstimee(NoteEstimee noteEstimee) {
        this.noteEstimee = noteEstimee;
        if (noteEstimee != null) {
            noteEstimee.setSimulation(this);
        }
    }
}
