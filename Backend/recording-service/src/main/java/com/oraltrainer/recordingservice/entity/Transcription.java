package com.oraltrainer.recordingservice.entity;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

/**
 * Texte de la réponse, envoyé par le navigateur ou saisi par l'apprenant.
 */
@Entity
public class Transcription {

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 4000)
    private String texte;

    private String langue;

    private String moteur;

    private double confiance;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "enregistrement_id")
    @JsonIgnore
    private Enregistrement enregistrement;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTexte() { return texte; }
    public void setTexte(String texte) { this.texte = texte; }

    public String getLangue() { return langue; }
    public void setLangue(String langue) { this.langue = langue; }

    public String getMoteur() { return moteur; }
    public void setMoteur(String moteur) { this.moteur = moteur; }

    public double getConfiance() { return confiance; }
    public void setConfiance(double confiance) { this.confiance = confiance; }

    public Enregistrement getEnregistrement() { return enregistrement; }
    public void setEnregistrement(Enregistrement enregistrement) { this.enregistrement = enregistrement; }
}
