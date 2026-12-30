package com.oraltrainer.classroomservice.entity;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

/**
 * Lien unique entre un apprenant et une classe.
 */
@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"classe_id", "apprenant_id"}))
public class Inscription {

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @Column(name = "apprenant_id", nullable = false)
    private Long apprenantId;

    private LocalDate dateInscription = LocalDate.now();

    @NotNull
    @Enumerated(EnumType.STRING)
    private StatutInscription statut = StatutInscription.ACTIVE;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "classe_id", nullable = false)
    @JsonIgnore
    private Classe classe;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getApprenantId() { return apprenantId; }
    public void setApprenantId(Long apprenantId) { this.apprenantId = apprenantId; }

    public LocalDate getDateInscription() { return dateInscription; }
    public void setDateInscription(LocalDate dateInscription) { this.dateInscription = dateInscription; }

    public StatutInscription getStatut() { return statut; }
    public void setStatut(StatutInscription statut) { this.statut = statut; }

    public Classe getClasse() { return classe; }
    public void setClasse(Classe classe) { this.classe = classe; }
}
