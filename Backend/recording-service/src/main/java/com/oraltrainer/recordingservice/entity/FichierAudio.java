package com.oraltrainer.recordingservice.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;

import java.util.UUID;

/**
 * Contenu binaire audio (modélisant GridFS MongoDB / stockage binaire).
 */
@Entity
public class FichierAudio {

    @Id
    private String id = UUID.randomUUID().toString();

    private Long enregistrementId;

    private String mimeType;

    private long taille;

    @Lob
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
