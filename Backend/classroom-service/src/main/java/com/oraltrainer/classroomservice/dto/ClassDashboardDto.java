package com.oraltrainer.classroomservice.dto;

import java.util.ArrayList;
import java.util.List;

/**
 * DTO représentant le tableau de bord calculé à la demande d'une classe via user-service et progress-service.
 */
public class ClassDashboardDto {

    private Long classeId;
    private String nom;
    private String niveau;
    private String statut;
    private UtilisateurDto formateur;
    private List<UtilisateurDto> apprenants = new ArrayList<>();
    private long nbApprenantsActifs;
    private int nbParcoursAssignes;
    private int nbCommentairesFormateur;
    private List<ProgressSummaryDto> progressions = new ArrayList<>();

    public Long getClasseId() { return classeId; }
    public void setClasseId(Long classeId) { this.classeId = classeId; }

    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }

    public String getNiveau() { return niveau; }
    public void setNiveau(String niveau) { this.niveau = niveau; }

    public String getStatut() { return statut; }
    public void setStatut(String statut) { this.statut = statut; }

    public UtilisateurDto getFormateur() { return formateur; }
    public void setFormateur(UtilisateurDto formateur) { this.formateur = formateur; }

    public List<UtilisateurDto> getApprenants() { return apprenants; }
    public void setApprenants(List<UtilisateurDto> apprenants) { this.apprenants = apprenants; }

    public long getNbApprenantsActifs() { return nbApprenantsActifs; }
    public void setNbApprenantsActifs(long nbApprenantsActifs) { this.nbApprenantsActifs = nbApprenantsActifs; }

    public int getNbParcoursAssignes() { return nbParcoursAssignes; }
    public void setNbParcoursAssignes(int nbParcoursAssignes) { this.nbParcoursAssignes = nbParcoursAssignes; }

    public int getNbCommentairesFormateur() { return nbCommentairesFormateur; }
    public void setNbCommentairesFormateur(int nbCommentairesFormateur) { this.nbCommentairesFormateur = nbCommentairesFormateur; }

    public List<ProgressSummaryDto> getProgressions() { return progressions; }
    public void setProgressions(List<ProgressSummaryDto> progressions) { this.progressions = progressions; }

    /** null tant qu'aucune note n'est connue : 0/20 serait une fausse moyenne. */
    private Double moyenneClasse;
    private List<Long> apprenantsEnDifficulte = new ArrayList<>();
    private boolean donneesPartielles;

    public Double getMoyenneClasse() { return moyenneClasse; }
    public void setMoyenneClasse(Double moyenneClasse) { this.moyenneClasse = moyenneClasse; }
    public List<Long> getApprenantsEnDifficulte() { return apprenantsEnDifficulte; }
    public void setApprenantsEnDifficulte(List<Long> apprenantsEnDifficulte) { this.apprenantsEnDifficulte = apprenantsEnDifficulte; }
    public boolean isDonneesPartielles() { return donneesPartielles; }
    public void setDonneesPartielles(boolean donneesPartielles) { this.donneesPartielles = donneesPartielles; }
}
