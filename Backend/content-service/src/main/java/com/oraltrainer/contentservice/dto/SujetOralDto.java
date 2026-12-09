package com.oraltrainer.contentservice.dto;

import com.oraltrainer.contentservice.entity.StatutPublication;

/**
 * DTO représentant un sujet d'épreuve orale.
 */
public class SujetOralDto {

    private Long id;
    private String titre;
    private String theme;
    private String consigne;
    private int dureePreparationSec;
    private StatutPublication statut;
    private CertificationDto certification;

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

    public CertificationDto getCertification() { return certification; }
    public void setCertification(CertificationDto certification) { this.certification = certification; }
}
