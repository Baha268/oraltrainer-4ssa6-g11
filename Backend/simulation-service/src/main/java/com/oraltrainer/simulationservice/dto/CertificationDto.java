package com.oraltrainer.simulationservice.dto;

/**
 * DTO représentant une certification linguistique retournée par content-service.
 */
public class CertificationDto {

    private Long id;
    private String code;
    private String libelle;
    private String langue;
    private String niveauCible;
    private String niveauMinimalAttestation;
    private int nbEpreuvesRequises;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getLibelle() { return libelle; }
    public void setLibelle(String libelle) { this.libelle = libelle; }

    public String getLangue() { return langue; }
    public void setLangue(String langue) { this.langue = langue; }

    public String getNiveauCible() { return niveauCible; }
    public void setNiveauCible(String niveauCible) { this.niveauCible = niveauCible; }

    public String getNiveauMinimalAttestation() { return niveauMinimalAttestation; }
    public void setNiveauMinimalAttestation(String niveauMinimalAttestation) { this.niveauMinimalAttestation = niveauMinimalAttestation; }

    public int getNbEpreuvesRequises() { return nbEpreuvesRequises; }
    public void setNbEpreuvesRequises(int nbEpreuvesRequises) { this.nbEpreuvesRequises = nbEpreuvesRequises; }

    /** Vrai lorsque content-service n'a pas répondu (fallback OpenFeign). */
    private boolean indisponible;

    public boolean isIndisponible() { return indisponible; }
    public void setIndisponible(boolean indisponible) { this.indisponible = indisponible; }
}
