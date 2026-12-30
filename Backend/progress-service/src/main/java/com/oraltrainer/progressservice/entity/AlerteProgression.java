package com.oraltrainer.progressservice.entity;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

/**
 * Alerte de suivi (stagnation, baisse, inactivité ou objectif en retard) destinée au formateur.
 */
@Entity
public class AlerteProgression {

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @Enumerated(EnumType.STRING)
    private TypeAlerte type;

    @NotBlank
    @Column(length = 1000)
    private String message;

    private Long formateurId;

    private boolean traitee = false;

    private LocalDateTime dateCreation = LocalDateTime.now();

    @Transient
    private Long userId;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "progression_id")
    @JsonIgnore
    private Progression progression;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public TypeAlerte getType() { return type; }
    public void setType(TypeAlerte type) { this.type = type; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public Long getFormateurId() { return formateurId; }
    public void setFormateurId(Long formateurId) { this.formateurId = formateurId; }

    public boolean isTraitee() { return traitee; }
    public void setTraitee(boolean traitee) { this.traitee = traitee; }

    public LocalDateTime getDateCreation() { return dateCreation; }
    public void setDateCreation(LocalDateTime dateCreation) { this.dateCreation = dateCreation; }

    public Long getUserId() { return progression != null ? progression.getUserId() : userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public Progression getProgression() { return progression; }
    public void setProgression(Progression progression) { this.progression = progression; }
}
