package com.oraltrainer.contentservice.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.hibernate.annotations.Fetch;
import org.hibernate.annotations.FetchMode;

import java.util.ArrayList;
import java.util.List;

/**
 * Exercice d'entraînement ciblé rattaché à un sujet et associé à des tags CECRL.
 */
@Entity
public class Exercice {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    private String titre;

    @Column(length = 2000)
    private String consigne;

    @NotNull
    @Enumerated(EnumType.STRING)
    private TypeExercice type;

    @NotNull
    @Enumerated(EnumType.STRING)
    private NiveauCECRL niveau;

    @ElementCollection(fetch = FetchType.EAGER)
    @Fetch(FetchMode.SUBSELECT)
    @CollectionTable(name = "exercice_tags", joinColumns = @JoinColumn(name = "exercice_id"))
    @Column(name = "tag")
    private List<String> tags = new ArrayList<>();

    @NotNull
    @Enumerated(EnumType.STRING)
    private StatutPublication statut = StatutPublication.BROUILLON;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "sujet_id")
    private SujetOral sujet;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "grille_id")
    private GrilleEvaluation grille;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTitre() { return titre; }
    public void setTitre(String titre) { this.titre = titre; }

    public String getConsigne() { return consigne; }
    public void setConsigne(String consigne) { this.consigne = consigne; }

    public TypeExercice getType() { return type; }
    public void setType(TypeExercice type) { this.type = type; }

    public NiveauCECRL getNiveau() { return niveau; }
    public void setNiveau(NiveauCECRL niveau) { this.niveau = niveau; }

    public List<String> getTags() { return tags; }
    public void setTags(List<String> tags) { this.tags = tags != null ? tags : new ArrayList<>(); }

    public StatutPublication getStatut() { return statut; }
    public void setStatut(StatutPublication statut) { this.statut = statut; }

    public SujetOral getSujet() { return sujet; }
    public void setSujet(SujetOral sujet) { this.sujet = sujet; }

    public GrilleEvaluation getGrille() { return grille; }
    public void setGrille(GrilleEvaluation grille) { this.grille = grille; }
}
