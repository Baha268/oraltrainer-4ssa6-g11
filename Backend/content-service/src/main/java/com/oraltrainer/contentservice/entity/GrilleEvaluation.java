package com.oraltrainer.contentservice.entity;

import jakarta.validation.Valid;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.hibernate.annotations.Fetch;
import org.hibernate.annotations.FetchMode;

import java.util.ArrayList;
import java.util.List;

/**
 * Grille d'évaluation regroupant des critères dont la somme des pondérations vaut 100 %.
 */
@Entity
public class GrilleEvaluation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    private String nom;

    @NotNull
    @Enumerated(EnumType.STRING)
    private NiveauCECRL niveau;

    @OneToMany(mappedBy = "grille", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @Fetch(FetchMode.SUBSELECT)
    @Valid
    private List<CritereEvaluation> criteres = new ArrayList<>();

    public void addCritere(CritereEvaluation critere) {
        critere.setGrille(this);
        criteres.add(critere);
    }

    public void replaceCriteres(List<CritereEvaluation> nouveaux) {
        // Copie avant clear() : la liste reçue peut être celle de la grille elle-même
        List<CritereEvaluation> copie = nouveaux != null ? new ArrayList<>(nouveaux) : new ArrayList<>();
        criteres.clear();
        copie.forEach(this::addCritere);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }

    public NiveauCECRL getNiveau() { return niveau; }
    public void setNiveau(NiveauCECRL niveau) { this.niveau = niveau; }

    public List<CritereEvaluation> getCriteres() { return criteres; }
    public void setCriteres(List<CritereEvaluation> criteres) { replaceCriteres(criteres); }
}
