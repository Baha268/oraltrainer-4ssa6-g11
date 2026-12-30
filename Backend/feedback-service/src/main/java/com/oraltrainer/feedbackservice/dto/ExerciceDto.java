package com.oraltrainer.feedbackservice.dto;

import java.util.ArrayList;
import java.util.List;

/**
 * DTO représentant un exercice récupéré depuis content-service.
 */
public class ExerciceDto {

    private Long id;
    private String titre;
    private String consigne;
    private String type;
    private String niveau;
    private List<String> tags = new ArrayList<>();
    private String statut;
    private GrilleEvaluationDto grille;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTitre() { return titre; }
    public void setTitre(String titre) { this.titre = titre; }

    public String getConsigne() { return consigne; }
    public void setConsigne(String consigne) { this.consigne = consigne; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getNiveau() { return niveau; }
    public void setNiveau(String niveau) { this.niveau = niveau; }

    public List<String> getTags() { return tags; }
    public void setTags(List<String> tags) { this.tags = tags; }

    public String getStatut() { return statut; }
    public void setStatut(String statut) { this.statut = statut; }

    public GrilleEvaluationDto getGrille() { return grille; }
    public void setGrille(GrilleEvaluationDto grille) { this.grille = grille; }

    /** Vrai lorsque content-service n'a pas répondu (fallback OpenFeign). */
    private boolean indisponible;

    public boolean isIndisponible() { return indisponible; }
    public void setIndisponible(boolean indisponible) { this.indisponible = indisponible; }
}
