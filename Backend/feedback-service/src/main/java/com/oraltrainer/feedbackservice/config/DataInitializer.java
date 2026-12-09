package com.oraltrainer.feedbackservice.config;

import com.oraltrainer.feedbackservice.entity.*;
import com.oraltrainer.feedbackservice.repository.FeedbackRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * Initialise un feedback pédagogique complet au démarrage.
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private final FeedbackRepository repository;

    public DataInitializer(FeedbackRepository repository) {
        this.repository = repository;
    }

    @Override
    public void run(String... args) {
        if (repository.count() > 0) {
            return;
        }

        Feedback fb = new Feedback();
        fb.setUserId(1L);
        fb.setRecordingId(1L);
        fb.setExerciseId(1L);
        fb.setScoreGlobal(15.2);
        fb.setNiveauEstime(NiveauCECRL.B2);
        fb.setStatut(StatutFeedback.GENERE);
        fb.setDateGeneration(LocalDateTime.now().minusMinutes(10));

        fb.addScoreCritere(score(CodeCritere.PRONONCIATION, 15.5, "Excellente articulation sur l'ensemble de l'exposé"));
        fb.addScoreCritere(score(CodeCritere.FLUIDITE, 15.0, "Débit régulier, quelques hésitations mineures"));
        fb.addScoreCritere(score(CodeCritere.COHERENCE, 15.0, "Connecteurs logiques bien utilisés"));

        fb.addCorrection(correction(TypeCorrection.REFORMULATION, "le télétravail améliore la flexibilité", "le travail à distance favorise la souplesse organisationnelle", "Formulation plus soutenue adaptée au niveau B2", 14));
        fb.addCorrection(correction(TypeCorrection.GRAMMAIRE, "nécessite une bonne organisation", "exige une organisation rigoureuse", "Lexique plus précis", 48));

        fb.addRecommandation(recommandation("Travailler les transitions argumentatives entre avantages et limites", 1, 1L));
        fb.addRecommandation(recommandation("S'entraîner sur l'accentuation des mots longs", 2, 2L));

        repository.save(fb);
    }

    private ScoreCritere score(CodeCritere critere, double valeur, String commentaire) {
        ScoreCritere sc = new ScoreCritere();
        sc.setCritere(critere);
        sc.setScore(valeur);
        sc.setCommentaire(commentaire);
        return sc;
    }

    private Correction correction(TypeCorrection type, String original, String proposition, String explication, int pos) {
        Correction c = new Correction();
        c.setType(type);
        c.setExtraitOriginal(original);
        c.setProposition(proposition);
        c.setExplication(explication);
        c.setPosition(pos);
        return c;
    }

    private Recommandation recommandation(String desc, int priorite, Long exerciseId) {
        Recommandation r = new Recommandation();
        r.setDescription(desc);
        r.setPriorite(priorite);
        r.setExerciseId(exerciseId);
        return r;
    }
}
