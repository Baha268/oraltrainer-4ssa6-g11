package com.oraltrainer.classroomservice.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.hibernate.annotations.Fetch;
import org.hibernate.annotations.FetchMode;

import java.util.ArrayList;
import java.util.List;

/**
 * Classe d'apprenants rattachée à un établissement et encadrée par un formateur.
 */
@Entity
public class Classe {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    private String nom;

    @NotNull
    @Enumerated(EnumType.STRING)
    private NiveauCECRL niveau = NiveauCECRL.B2;

    @NotBlank
    private String anneeScolaire = "2026-2027";

    @NotNull
    private Long formateurId;

    @NotNull
    @Enumerated(EnumType.STRING)
    private StatutClasse statut = StatutClasse.OUVERTE;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "etablissement_id")
    private Etablissement etablissement;

    @OneToMany(mappedBy = "classe", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @Fetch(FetchMode.SUBSELECT)
    private List<Inscription> inscriptions = new ArrayList<>();

    @OneToMany(mappedBy = "classe", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @Fetch(FetchMode.SUBSELECT)
    private List<ParcoursAssigne> parcours = new ArrayList<>();

    @OneToMany(mappedBy = "classe", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @Fetch(FetchMode.SUBSELECT)
    private List<CommentaireFormateur> commentaires = new ArrayList<>();

    public void addInscription(Inscription inscription) {
        inscription.setClasse(this);
        inscriptions.add(inscription);
    }

    public void addParcours(ParcoursAssigne p) {
        p.setClasse(this);
        parcours.add(p);
    }

    public void addCommentaire(CommentaireFormateur c) {
        c.setClasse(this);
        commentaires.add(c);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }

    public NiveauCECRL getNiveau() { return niveau; }
    public void setNiveau(NiveauCECRL niveau) { this.niveau = niveau; }

    public String getAnneeScolaire() { return anneeScolaire; }
    public void setAnneeScolaire(String anneeScolaire) { this.anneeScolaire = anneeScolaire; }

    public Long getFormateurId() { return formateurId; }
    public void setFormateurId(Long formateurId) { this.formateurId = formateurId; }

    public StatutClasse getStatut() { return statut; }
    public void setStatut(StatutClasse statut) { this.statut = statut; }

    public Etablissement getEtablissement() { return etablissement; }
    public void setEtablissement(Etablissement etablissement) { this.etablissement = etablissement; }

    public List<Inscription> getInscriptions() { return inscriptions; }
    public void setInscriptions(List<Inscription> inscriptions) {
        this.inscriptions.clear();
        if (inscriptions != null) inscriptions.forEach(this::addInscription);
    }

    public List<ParcoursAssigne> getParcours() { return parcours; }
    public void setParcours(List<ParcoursAssigne> parcours) {
        this.parcours.clear();
        if (parcours != null) parcours.forEach(this::addParcours);
    }

    public List<CommentaireFormateur> getCommentaires() { return commentaires; }
    public void setCommentaires(List<CommentaireFormateur> commentaires) {
        this.commentaires.clear();
        if (commentaires != null) commentaires.forEach(this::addCommentaire);
    }
}
