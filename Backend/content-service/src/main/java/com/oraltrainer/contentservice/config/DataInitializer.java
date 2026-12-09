package com.oraltrainer.contentservice.config;

import com.oraltrainer.contentservice.entity.*;
import com.oraltrainer.contentservice.repository.CertificationRepository;
import com.oraltrainer.contentservice.repository.ExerciceRepository;
import com.oraltrainer.contentservice.repository.GrilleEvaluationRepository;
import com.oraltrainer.contentservice.repository.SujetOralRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Initialise des données de test CECRL au démarrage si la base est vide.
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private final GrilleEvaluationRepository grilleRepo;
    private final CertificationRepository certRepo;
    private final SujetOralRepository sujetRepo;
    private final ExerciceRepository exerciceRepo;

    public DataInitializer(
            GrilleEvaluationRepository grilleRepo,
            CertificationRepository certRepo,
            SujetOralRepository sujetRepo,
            ExerciceRepository exerciceRepo
    ) {
        this.grilleRepo = grilleRepo;
        this.certRepo = certRepo;
        this.sujetRepo = sujetRepo;
        this.exerciceRepo = exerciceRepo;
    }

    @Override
    public void run(String... args) {
        if (certRepo.count() > 0) {
            return;
        }
        try {
            seedData();
        } catch (DataIntegrityViolationException ignored) {
            // Déjà initialisé en parallèle par une autre instance content-service (:8082 / :8092)
        }
    }

    private void seedData() {

        GrilleEvaluation grilleB2 = new GrilleEvaluation();
        grilleB2.setNom("Grille CECRL B2");
        grilleB2.setNiveau(NiveauCECRL.B2);
        grilleB2.addCritere(critere(CodeCritere.PRONONCIATION, "Articulation et clarté phonétique", 20.0));
        grilleB2.addCritere(critere(CodeCritere.FLUIDITE, "Aisance et continuité du débit", 20.0));
        grilleB2.addCritere(critere(CodeCritere.INTONATION, "Prosodie et accentuation naturelle", 15.0));
        grilleB2.addCritere(critere(CodeCritere.GRAMMAIRE, "Maîtrise des structures syntaxiques", 15.0));
        grilleB2.addCritere(critere(CodeCritere.LEXIQUE, "Richesse et précision du vocabulaire", 15.0));
        grilleB2.addCritere(critere(CodeCritere.COHERENCE, "Organisation logique du discours", 15.0));
        grilleB2 = grilleRepo.save(grilleB2);

        Certification delfB2 = new Certification();
        delfB2.setCode("DELF-B2");
        delfB2.setLibelle("Diplôme d'Études en Langue Française B2");
        delfB2.setLangue("FR");
        delfB2.setNiveauCible(NiveauCECRL.B2);
        delfB2.setNiveauMinimalAttestation(NiveauCECRL.B2);
        delfB2.setNbEpreuvesRequises(2);
        delfB2.setGrille(grilleB2);
        delfB2 = certRepo.save(delfB2);

        Certification ieltsB2 = new Certification();
        ieltsB2.setCode("IELTS-B2");
        ieltsB2.setLibelle("IELTS Speaking Academic (Band 6.0 / B2)");
        ieltsB2.setLangue("EN");
        ieltsB2.setNiveauCible(NiveauCECRL.B2);
        ieltsB2.setNiveauMinimalAttestation(NiveauCECRL.B1);
        ieltsB2.setNbEpreuvesRequises(3);
        ieltsB2.setGrille(grilleB2);
        ieltsB2 = certRepo.save(ieltsB2);

        SujetOral sujet1 = new SujetOral();
        sujet1.setTitre("Le télétravail dans les entreprises modernes");
        sujet1.setTheme("Société et travail");
        sujet1.setConsigne("Présentez les avantages et les limites du télétravail puis défendez votre point de vue.");
        sujet1.setDureePreparationSec(300);
        sujet1.setStatut(StatutPublication.PUBLIE);
        sujet1.setCertification(delfB2);
        sujet1 = sujetRepo.save(sujet1);

        SujetOral sujet2 = new SujetOral();
        sujet2.setTitre("Artificial Intelligence in Higher Education");
        sujet2.setTheme("Technology & Education");
        sujet2.setConsigne("Discuss how AI tools are reshaping university learning and assessment.");
        sujet2.setDureePreparationSec(180);
        sujet2.setStatut(StatutPublication.PUBLIE);
        sujet2.setCertification(ieltsB2);
        sujet2 = sujetRepo.save(sujet2);

        Exercice ex1 = new Exercice();
        ex1.setTitre("Argumentation structurée sur la transition numérique");
        ex1.setConsigne("Exprimez un avis argumenté en 2 minutes avec au moins 3 connecteurs logiques.");
        ex1.setType(TypeExercice.ARGUMENTATION);
        ex1.setNiveau(NiveauCECRL.B2);
        ex1.setTags(List.of("coherence", "grammaire", "teletravail"));
        ex1.setStatut(StatutPublication.PUBLIE);
        ex1.setSujet(sujet1);
        ex1.setGrille(grilleB2);
        exerciceRepo.save(ex1);

        Exercice ex2 = new Exercice();
        ex2.setTitre("Lecture expressive et accentuation anglaise");
        ex2.setConsigne("Lisez le paragraphe à voix haute en respectant les pauses et l'intonation.");
        ex2.setType(TypeExercice.PRONONCIATION);
        ex2.setNiveau(NiveauCECRL.B2);
        ex2.setTags(List.of("prononciation", "fluidite", "intonation"));
        ex2.setStatut(StatutPublication.PUBLIE);
        ex2.setSujet(sujet2);
        ex2.setGrille(grilleB2);
        exerciceRepo.save(ex2);
    }

    private CritereEvaluation critere(CodeCritere code, String description, double ponderation) {
        CritereEvaluation c = new CritereEvaluation();
        c.setCode(code);
        c.setDescription(description);
        c.setPonderation(ponderation);
        return c;
    }
}
