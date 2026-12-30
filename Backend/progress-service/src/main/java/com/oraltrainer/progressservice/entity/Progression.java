package com.oraltrainer.progressservice.entity;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import org.hibernate.annotations.Fetch;
import org.hibernate.annotations.FetchMode;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Carnet de suivi d'un apprenant regroupant historique, objectifs, alertes et attestations.
 */
@Entity
public class Progression {

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @Column(unique = true, nullable = false)
    private Long userId;

    @NotNull
    @Enumerated(EnumType.STRING)
    private NiveauCECRL niveauActuel = NiveauCECRL.B1;

    @NotNull
    @Enumerated(EnumType.STRING)
    private Tendance tendance = Tendance.STABLE;

    private LocalDateTime derniereActivite = LocalDateTime.now();

    private LocalDateTime dateMaj = LocalDateTime.now();

    @OneToMany(mappedBy = "progression", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @Fetch(FetchMode.SUBSELECT)
    private List<HistoriqueScore> historiques = new ArrayList<>();

    @OneToMany(mappedBy = "progression", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @Fetch(FetchMode.SUBSELECT)
    private List<Objectif> objectifs = new ArrayList<>();

    @OneToMany(mappedBy = "progression", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @Fetch(FetchMode.SUBSELECT)
    private List<AlerteProgression> alertes = new ArrayList<>();

    @OneToMany(mappedBy = "progression", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @Fetch(FetchMode.SUBSELECT)
    private List<Attestation> attestations = new ArrayList<>();

    public void addHistorique(HistoriqueScore h) {
        h.setProgression(this);
        historiques.add(h);
    }

    public void addObjectif(Objectif o) {
        o.setProgression(this);
        objectifs.add(o);
    }

    public void addAlerte(AlerteProgression a) {
        a.setProgression(this);
        alertes.add(a);
    }

    public void addAttestation(Attestation att) {
        att.setProgression(this);
        attestations.add(att);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public NiveauCECRL getNiveauActuel() { return niveauActuel; }
    public void setNiveauActuel(NiveauCECRL niveauActuel) { this.niveauActuel = niveauActuel; }

    public Tendance getTendance() { return tendance; }
    public void setTendance(Tendance tendance) { this.tendance = tendance; }

    public LocalDateTime getDerniereActivite() { return derniereActivite; }
    public void setDerniereActivite(LocalDateTime derniereActivite) { this.derniereActivite = derniereActivite; }

    public LocalDateTime getDateMaj() { return dateMaj; }
    public void setDateMaj(LocalDateTime dateMaj) { this.dateMaj = dateMaj; }

    public List<HistoriqueScore> getHistoriques() { return historiques; }
    public void setHistoriques(List<HistoriqueScore> historiques) {
        // Copie avant clear() : la liste reçue peut être celle de l'entité elle-même
        List<HistoriqueScore> copie = historiques != null ? new ArrayList<>(historiques) : new ArrayList<>();
        this.historiques.clear();
        copie.forEach(this::addHistorique);
    }

    public List<Objectif> getObjectifs() { return objectifs; }
    public void setObjectifs(List<Objectif> objectifs) {
        // Copie avant clear() : la liste reçue peut être celle de l'entité elle-même
        List<Objectif> copie = objectifs != null ? new ArrayList<>(objectifs) : new ArrayList<>();
        this.objectifs.clear();
        copie.forEach(this::addObjectif);
    }

    public List<AlerteProgression> getAlertes() { return alertes; }
    public void setAlertes(List<AlerteProgression> alertes) {
        // Copie avant clear() : la liste reçue peut être celle de l'entité elle-même
        List<AlerteProgression> copie = alertes != null ? new ArrayList<>(alertes) : new ArrayList<>();
        this.alertes.clear();
        copie.forEach(this::addAlerte);
    }

    public List<Attestation> getAttestations() { return attestations; }
    public void setAttestations(List<Attestation> attestations) {
        // Copie avant clear() : la liste reçue peut être celle de l'entité elle-même
        List<Attestation> copie = attestations != null ? new ArrayList<>(attestations) : new ArrayList<>();
        this.attestations.clear();
        copie.forEach(this::addAttestation);
    }
}
