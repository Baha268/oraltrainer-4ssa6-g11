package com.oraltrainer.progressservice.entity;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Attestation CECRL délivrée lorsqu'une certification est atteinte.
 */
@Entity
public class Attestation {

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    private Long certificationId;

    @NotNull
    @Enumerated(EnumType.STRING)
    private NiveauCECRL niveau;

    @Column(unique = true, nullable = false)
    private String codeVerification = "ORAL-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();

    private LocalDateTime dateEmission = LocalDateTime.now();

    @Transient
    private Long userId;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "progression_id")
    @JsonIgnore
    private Progression progression;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getCertificationId() { return certificationId; }
    public void setCertificationId(Long certificationId) { this.certificationId = certificationId; }

    public NiveauCECRL getNiveau() { return niveau; }
    public void setNiveau(NiveauCECRL niveau) { this.niveau = niveau; }

    public String getCodeVerification() { return codeVerification; }
    public void setCodeVerification(String codeVerification) { this.codeVerification = codeVerification; }

    public LocalDateTime getDateEmission() { return dateEmission; }
    public void setDateEmission(LocalDateTime dateEmission) { this.dateEmission = dateEmission; }

    public Long getUserId() { return progression != null ? progression.getUserId() : userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public Progression getProgression() { return progression; }
    public void setProgression(Progression progression) { this.progression = progression; }
}
