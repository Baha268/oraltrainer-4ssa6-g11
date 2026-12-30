package com.oraltrainer.feedbackservice.service;

import com.oraltrainer.feedbackservice.dto.AnalyseVocaleDto;
import com.oraltrainer.feedbackservice.dto.CritereEvaluationDto;
import com.oraltrainer.feedbackservice.dto.GrilleEvaluationDto;
import com.oraltrainer.feedbackservice.dto.TranscriptionDto;
import com.oraltrainer.feedbackservice.entity.CodeCritere;
import com.oraltrainer.feedbackservice.entity.Feedback;
import com.oraltrainer.feedbackservice.entity.Recommandation;
import com.oraltrainer.feedbackservice.entity.ScoreCritere;
import com.oraltrainer.feedbackservice.entity.TypeCorrection;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Construit le feedback à partir de données réelles : analyse vocale (recording-service),
 * transcription, et pondérations de la grille CECRL (content-service).
 * Un critère sans donnée n'est pas noté, et son poids est réparti sur les autres.
 */
@Component
public class FeedbackGenerator {

    /** Utilisée si l'exercice n'a pas de grille ou si content-service est arrêté. */
    private static final Map<CodeCritere, Double> GRILLE_PAR_DEFAUT = Map.of(
            CodeCritere.PRONONCIATION, 20.0, CodeCritere.FLUIDITE, 20.0, CodeCritere.INTONATION, 15.0,
            CodeCritere.GRAMMAIRE, 15.0, CodeCritere.LEXIQUE, 15.0, CodeCritere.COHERENCE, 15.0);

    /** Valeur distribuée par le Config Server (feedback-service.properties). */
    @Value("${oraltrain.feedback.seuil-recommandation:14}")
    private double seuilRecommandation;

    private final TextAnalyzer textAnalyzer;

    public FeedbackGenerator(TextAnalyzer textAnalyzer) {
        this.textAnalyzer = textAnalyzer;
    }

    /** Remplit notes, corrections et recommandations. Renvoie false si aucune donnée n'est exploitable. */
    public boolean remplir(Feedback feedback, AnalyseVocaleDto analyse, TranscriptionDto transcription, GrilleEvaluationDto grille) {
        Map<CodeCritere, ScoreCritere> notes = new EnumMap<>(CodeCritere.class);
        noterLaVoix(notes, analyse);
        noterLeTexte(notes, feedback, transcription);

        Map<CodeCritere, Double> poids = ponderations(grille);
        poids.forEach((code, valeur) -> {
            ScoreCritere note = notes.get(code);
            if (note != null && valeur > 0) {
                note.setPonderation(valeur);
                feedback.addScoreCritere(note);
            }
        });
        if (feedback.getScoresCriteres().isEmpty()) {
            return false;
        }
        feedback.setScoreGlobal(moyennePonderee(feedback.getScoresCriteres()));
        feedback.setNiveauEstime(BaremeCecrl.niveau(feedback.getScoreGlobal()));
        recommander(feedback);
        return true;
    }

    public static double moyennePonderee(List<ScoreCritere> scores) {
        double totalPoids = scores.stream().mapToDouble(FeedbackGenerator::poids).sum();
        double somme = scores.stream().mapToDouble(sc -> sc.getScoreRetenu() * poids(sc)).sum();
        return totalPoids == 0 ? 0 : Math.round(somme / totalPoids * 10.0) / 10.0;
    }

    private static double poids(ScoreCritere score) {
        return score.getPonderation() != null ? score.getPonderation() : 1.0;
    }

    private void noterLaVoix(Map<CodeCritere, ScoreCritere> notes, AnalyseVocaleDto analyse) {
        if (analyse == null) {
            return;
        }
        String debit = analyse.getDebitMotsParMin() > 0 ? ", débit de %.0f mots/min".formatted(analyse.getDebitMotsParMin()) : "";
        noter(notes, CodeCritere.FLUIDITE, analyse.getScoreFluidite(),
                "%d pause(s) de plus de 0,3 s%s.".formatted(analyse.getNbPauses(), debit));
        noter(notes, CodeCritere.INTONATION, analyse.getScoreIntonation(),
                "Hauteur moyenne de %.0f Hz, variation de %.0f Hz.".formatted(analyse.getHauteurMoyenneHz(), analyse.getVariationHauteur()));
        if (analyse.getScorePrononciation() != null) {
            noter(notes, CodeCritere.PRONONCIATION, analyse.getScorePrononciation().getScoreGlobal(),
                    "Estimée d'après la facilité avec laquelle la parole a été reconnue.");
        }
    }

    private void noterLeTexte(Map<CodeCritere, ScoreCritere> notes, Feedback feedback, TranscriptionDto transcription) {
        if (transcription == null) {
            return;
        }
        TextAnalyzer.Resultat texte = textAnalyzer.analyser(transcription.getTexte(), transcription.getLangue());
        texte.corrections().forEach(feedback::addCorrection);
        if (!texte.exploitable()) {
            return;
        }
        long erreurs = texte.corrections().stream().filter(c -> c.getType() == TypeCorrection.GRAMMAIRE).count();
        // Des règles ne prouvent pas une grammaire parfaite : la note automatique est plafonnée à 16
        noter(notes, CodeCritere.GRAMMAIRE, Math.max(4, 16 - 2.5 * erreurs),
                erreurs == 0 ? "Aucune erreur fréquente détectée." : erreurs + " erreur(s) fréquente(s) détectée(s), voir les corrections.");
        noter(notes, CodeCritere.LEXIQUE, Math.max(4, Math.min(18, 2.2 * texte.indiceLexical())),
                "%d mots, indice de variété %.1f.".formatted(texte.nbMots(), texte.indiceLexical()));
        double coherence = switch (texte.connecteurs().size()) {
            case 0 -> 6;
            case 1 -> 9;
            case 2 -> 12;
            case 3 -> 14.5;
            case 4 -> 16;
            default -> 17.5;
        };
        noter(notes, CodeCritere.COHERENCE, coherence, texte.connecteurs().isEmpty()
                ? "Aucun connecteur logique repéré."
                : "Connecteurs utilisés : " + String.join(", ", texte.connecteurs()) + ".");
    }

    private void noter(Map<CodeCritere, ScoreCritere> notes, CodeCritere critere, double valeur, String commentaire) {
        ScoreCritere note = new ScoreCritere();
        note.setCritere(critere);
        note.setScore(Math.round(valeur * 10.0) / 10.0);
        note.setCommentaire(commentaire);
        notes.put(critere, note);
    }

    private Map<CodeCritere, Double> ponderations(GrilleEvaluationDto grille) {
        Map<CodeCritere, Double> poids = new EnumMap<>(CodeCritere.class);
        if (grille != null && grille.getCriteres() != null) {
            for (CritereEvaluationDto critere : grille.getCriteres()) {
                poids.put(CodeCritere.valueOf(critere.getCode()), critere.getPonderation());
            }
        }
        if (poids.isEmpty()) {
            poids.putAll(GRILLE_PAR_DEFAUT);
        }
        return poids;
    }

    private void recommander(Feedback feedback) {
        List<ScoreCritere> faibles = feedback.getScoresCriteres().stream()
                .filter(sc -> sc.getScore() < seuilRecommandation)
                .sorted(Comparator.comparingDouble(ScoreCritere::getScore))
                .limit(3)
                .toList();
        int priorite = 1;
        for (ScoreCritere faible : faibles) {
            Recommandation r = new Recommandation();
            r.setPriorite(priorite++);
            r.setExerciseId(feedback.getExerciseId());
            r.setDescription(conseil(faible.getCritere()));
            feedback.addRecommandation(r);
        }
    }

    private String conseil(CodeCritere critere) {
        return switch (critere) {
            case PRONONCIATION -> "Lisez un paragraphe à voix haute en articulant chaque syllabe, puis réécoutez-vous.";
            case FLUIDITE -> "Refaites l'exposé avec un plan de trois mots-clés pour réduire les longues pauses.";
            case INTONATION -> "Faites monter la voix sur les idées importantes et descendre en fin de phrase.";
            case GRAMMAIRE -> "Revoyez les corrections proposées et reformulez chaque phrase à l'oral.";
            case LEXIQUE -> "Préparez cinq mots précis sur le thème et placez-les dans votre réponse.";
            case COHERENCE -> "Structurez avec au moins trois connecteurs : d'abord, cependant, en conclusion.";
        };
    }
}
