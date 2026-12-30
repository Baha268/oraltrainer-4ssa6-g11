package com.oraltrainer.feedbackservice.service;

import com.oraltrainer.feedbackservice.entity.Correction;
import com.oraltrainer.feedbackservice.entity.TypeCorrection;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Analyse de la transcription par règles simples et explicables : richesse du vocabulaire,
 * connecteurs logiques et erreurs fréquentes à l'oral, en français et en anglais.
 */
@Component
public class TextAnalyzer {

    /** En dessous, le texte est trop court pour juger la grammaire, le lexique ou la cohérence. */
    static final int MIN_WORDS = 15;

    public record Resultat(int nbMots, double indiceLexical, List<String> connecteurs, List<Correction> corrections) {
        public boolean exploitable() { return nbMots >= MIN_WORDS; }
    }

    private record Regle(Pattern motif, String remplacement, TypeCorrection type, String explication) {}

    private static final List<String> CONNECTEURS_FR = List.of(
            "d'abord", "premièrement", "deuxièmement", "ensuite", "puis", "enfin", "de plus", "en outre", "par ailleurs",
            "cependant", "toutefois", "néanmoins", "en revanche", "par contre", "mais", "car", "parce que", "puisque",
            "donc", "ainsi", "c'est pourquoi", "par conséquent", "en effet", "par exemple", "selon moi", "à mon avis",
            "d'une part", "d'autre part", "bien que", "en conclusion", "pour conclure");
    private static final List<String> CONNECTEURS_EN = List.of(
            "first", "firstly", "secondly", "then", "finally", "moreover", "furthermore", "in addition", "however",
            "although", "on the other hand", "but", "because", "since", "therefore", "so", "as a result",
            "for example", "for instance", "in my opinion", "in conclusion", "to conclude");

    private static final List<Regle> REGLES_FR = List.of(
            regle("si j'aurais", "si j'avais", TypeCorrection.GRAMMAIRE, "Après « si » de condition, on emploie l'imparfait, pas le conditionnel."),
            regle("si (on|il|elle|tu) aurai[st]", "si $1 avait", TypeCorrection.GRAMMAIRE, "Après « si » de condition, on emploie l'imparfait, pas le conditionnel."),
            regle("malgré que", "bien que", TypeCorrection.GRAMMAIRE, "« Bien que » suivi du subjonctif est la forme attendue."),
            regle("plus (pire|mieux|meilleure?)", "$1", TypeCorrection.GRAMMAIRE, "Ce mot est déjà un comparatif : « plus » est en trop."),
            regle("c'est les", "ce sont les", TypeCorrection.GRAMMAIRE, "Au registre soutenu, le verbe s'accorde avec le pluriel."),
            regle("il faut que je vais", "il faut que j'aille", TypeCorrection.GRAMMAIRE, "« Il faut que » demande le subjonctif."),
            regle("il faut que (je|tu|il|elle|on) fai[st]", "il faut que $1 fasse", TypeCorrection.GRAMMAIRE, "« Il faut que » demande le subjonctif."),
            regle("je vais au (médecin|coiffeur|dentiste)", "je vais chez le $1", TypeCorrection.GRAMMAIRE, "Avec une personne, on emploie « chez »."),
            regle("au jour d'aujourd'hui", "aujourd'hui", TypeCorrection.REFORMULATION, "Pléonasme : « aujourd'hui » suffit."),
            regle("beaucoup de choses", "de nombreux aspects", TypeCorrection.LEXIQUE, "Un mot précis vaut mieux que « choses »."));
    private static final List<Regle> REGLES_EN = List.of(
            regle("people is", "people are", TypeCorrection.GRAMMAIRE, "\"People\" is plural."),
            regle("(he|she|it) don't", "$1 doesn't", TypeCorrection.GRAMMAIRE, "Third person singular takes \"doesn't\"."),
            regle("i am agree", "I agree", TypeCorrection.GRAMMAIRE, "\"Agree\" is a verb: no \"am\"."),
            regle("more better", "better", TypeCorrection.GRAMMAIRE, "\"Better\" is already a comparative."),
            regle("informations", "information", TypeCorrection.LEXIQUE, "\"Information\" is uncountable."),
            regle("advices", "advice", TypeCorrection.LEXIQUE, "\"Advice\" is uncountable."),
            regle("if i would have", "if I had", TypeCorrection.GRAMMAIRE, "No \"would\" in the if-clause."));

    private static final Pattern MOT = Pattern.compile("[\\p{L}]+(?:['-][\\p{L}]+)*");
    private static final Pattern REPETITION = Pattern.compile("(?<![\\p{L}'])(\\p{L}{2,}) \\1(?![\\p{L}'])");
    private static final List<String> REPETITIONS_CORRECTES = List.of("nous", "vous", "that", "had");

    public Resultat analyser(String texte, String langue) {
        if (texte == null || texte.isBlank()) {
            return new Resultat(0, 0, List.of(), List.of());
        }
        boolean anglais = langue != null && langue.toLowerCase(Locale.ROOT).startsWith("en");
        String normalise = texte.replace('\u2019', '\'').toLowerCase(Locale.ROOT);

        List<String> mots = new ArrayList<>();
        Matcher matcher = MOT.matcher(normalise);
        while (matcher.find()) {
            mots.add(matcher.group());
        }
        // Indice de Guiraud : mots différents / racine du total, peu sensible à la longueur du texte
        double indice = mots.isEmpty() ? 0 : new HashSet<>(mots).size() / Math.sqrt(mots.size());
        List<String> connecteurs = (anglais ? CONNECTEURS_EN : CONNECTEURS_FR).stream()
                .filter(c -> expression(Pattern.quote(c)).matcher(normalise).find())
                .toList();
        return new Resultat(mots.size(), indice, connecteurs, chercherErreurs(normalise, anglais ? REGLES_EN : REGLES_FR));
    }

    private List<Correction> chercherErreurs(String texte, List<Regle> regles) {
        List<Correction> corrections = new ArrayList<>();
        for (Regle regle : regles) {
            Matcher m = regle.motif().matcher(texte);
            while (m.find()) {
                String proposition = regle.motif().matcher(m.group()).replaceFirst(regle.remplacement());
                corrections.add(correction(regle.type(), m.group(), proposition, regle.explication(), m.start()));
            }
        }
        Matcher repetition = REPETITION.matcher(texte);
        while (repetition.find()) {
            if (!REPETITIONS_CORRECTES.contains(repetition.group(1))) {
                corrections.add(correction(TypeCorrection.REFORMULATION, repetition.group(), repetition.group(1),
                        "Mot répété : marquez une courte pause plutôt que de le redire.", repetition.start()));
            }
        }
        return corrections;
    }

    private static Correction correction(TypeCorrection type, String original, String proposition, String explication, int position) {
        Correction c = new Correction();
        c.setType(type);
        c.setExtraitOriginal(original);
        c.setProposition(proposition);
        c.setExplication(explication);
        c.setPosition(position);
        return c;
    }

    private static Regle regle(String motif, String remplacement, TypeCorrection type, String explication) {
        return new Regle(expression(motif), remplacement, type, explication);
    }

    private static Pattern expression(String motif) {
        return Pattern.compile("(?<![\\p{L}'])" + motif + "(?![\\p{L}])");
    }
}
