package com.oraltrainer.simulationservice.service;

import com.oraltrainer.simulationservice.dto.SujetOralDto;
import com.oraltrainer.simulationservice.entity.RelanceExaminateur;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Prépare les questions de l'examinateur pour l'étape INTERACTION à partir du sujet lu dans content-service.
 */
@Component
public class RelanceGenerator {

    private static final List<String> FR = List.of(
            "Vous avez parlé de « %s ». Quel exemple concret, vécu ou observé, illustre votre position ?",
            "Que répondriez-vous à une personne qui pense exactement le contraire à propos de « %s » ?",
            "Si vous deviez proposer une seule mesure sur ce thème (%s), laquelle choisiriez-vous et pourquoi ?");
    private static final List<String> EN = List.of(
            "You talked about \"%s\". Can you give a concrete example that supports your view?",
            "What would you say to someone who completely disagrees with you about \"%s\"?",
            "If you could propose only one measure on this topic (%s), what would it be and why?");

    public List<RelanceExaminateur> generer(SujetOralDto sujet) {
        boolean anglais = sujet != null && sujet.getCertification() != null
                && "EN".equalsIgnoreCase(sujet.getCertification().getLangue());
        String titre = sujet != null && sujet.getTitre() != null ? sujet.getTitre() : "votre sujet";
        String theme = sujet != null && sujet.getTheme() != null ? sujet.getTheme() : titre;
        List<String> modeles = anglais ? EN : FR;
        List<RelanceExaminateur> relances = new ArrayList<>();
        for (int i = 0; i < modeles.size(); i++) {
            RelanceExaminateur relance = new RelanceExaminateur();
            relance.setOrdre(i + 1);
            relance.setQuestion(modeles.get(i).formatted(i == 2 ? theme : titre));
            relance.setDateEmission(LocalDateTime.now());
            relances.add(relance);
        }
        return relances;
    }
}
