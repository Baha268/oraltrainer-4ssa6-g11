package com.oraltrainer.contentservice.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Sujet d'épreuve orale rattaché à une certification.
 */
@Entity
public class SujetOral {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    private String titre;

    private String theme;

    @Column(length = 2000)
    private String consigne;

    @Min(0)
    private int dureePreparationSec = 180;

    @NotNull
    @Enumerated(EnumType.STRING)
    private StatutPublication statut = StatutPublication.BROUILLON;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "certification_id")
    private Certification certification;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTitre() { return titre; }
    public void setTitre(String titre) { this.titre = titre; }

    public String getTheme() { return theme; }
    public void setTheme(String theme) { this.theme = theme; }

    public String getConsigne() { return consigne; }
    public void setConsigne(String consigne) { this.consigne = consigne; }

    public int getDureePreparationSec() { return dureePreparationSec; }
    public void setDureePreparationSec(int dureePreparationSec) { this.dureePreparationSec = dureePreparationSec; }

    public StatutPublication getStatut() { return statut; }
    public void setStatut(StatutPublication statut) { this.statut = statut; }

    public Certification getCertification() { return certification; }
    public void setCertification(Certification certification) { this.certification = certification; }
}
