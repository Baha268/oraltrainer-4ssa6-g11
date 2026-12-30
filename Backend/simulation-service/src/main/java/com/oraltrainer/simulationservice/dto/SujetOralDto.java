package com.oraltrainer.simulationservice.dto;

/**
 * DTO représentant un sujet d'épreuve orale retourné par content-service.
 */
public class SujetOralDto {

    private Long id;
    private String titre;
    private String theme;
    private String consigne;
    private int dureePreparationSec;
    private String statut;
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

    public String getStatut() { return statut; }
    public void setStatut(String statut) { this.statut = statut; }

    public CertificationDto getCertification() { return certification; }
    public void setCertification(CertificationDto certification) { this.certification = certification; }

    /** Vrai lorsque content-service n'a pas répondu (fallback OpenFeign). */
    private boolean indisponible;

    public boolean isIndisponible() { return indisponible; }
    public void setIndisponible(boolean indisponible) { this.indisponible = indisponible; }
}
