package com.oraltrainer.recordingservice.entity;

import jakarta.persistence.Column;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;

import java.util.UUID;

/**
 * Contenu binaire audio, gardé dans la base du service à part des métadonnées de l'enregistrement.
 */
@Entity
public class FichierAudio {

    @Id
    private String id = UUID.randomUUID().toString();

    private Long enregistrementId;

    private String mimeType;

    private long taille;

    @Lob
    @Column(length = 25_000_000)
    @JsonIgnore
    private byte[] contenu;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public Long getEnregistrementId() { return enregistrementId; }
    public void setEnregistrementId(Long enregistrementId) { this.enregistrementId = enregistrementId; }

    public String getMimeType() { return mimeType; }
    public void setMimeType(String mimeType) { this.mimeType = mimeType; }

    public long getTaille() { return taille; }
    public void setTaille(long taille) { this.taille = taille; }

    public byte[] getContenu() { return contenu; }
    public void setContenu(byte[] contenu) { this.contenu = contenu; }
}
