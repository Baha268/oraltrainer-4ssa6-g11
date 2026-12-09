package com.oraltrainer.classroomservice.config;

import com.oraltrainer.classroomservice.entity.*;
import com.oraltrainer.classroomservice.repository.ClasseRepository;
import com.oraltrainer.classroomservice.repository.EtablissementRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Initialise un établissement, une classe, une inscription, un parcours et un commentaire au démarrage.
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private final EtablissementRepository etablissementRepository;
    private final ClasseRepository classeRepository;

    public DataInitializer(EtablissementRepository etablissementRepository, ClasseRepository classeRepository) {
        this.etablissementRepository = etablissementRepository;
        this.classeRepository = classeRepository;
    }

    @Override
    public void run(String... args) {
        if (etablissementRepository.count() > 0) {
            return;
        }

        Etablissement esprit = new Etablissement();
        esprit.setNom("ESPRIT - Pôle Langues");
        esprit.setAdresse("ZI Chotrana II, BP 160");
        esprit.setVille("Ariana");
        esprit = etablissementRepository.save(esprit);

        Classe classe = new Classe();
        classe.setNom("4SSA6-G1 Prépa DELF B2");
        classe.setNiveau(NiveauCECRL.B2);
        classe.setAnneeScolaire("2026-2027");
        classe.setFormateurId(2L);
        classe.setStatut(StatutClasse.OUVERTE);
        classe.setEtablissement(esprit);

        Inscription inscription = new Inscription();
        inscription.setApprenantId(1L);
        inscription.setDateInscription(LocalDate.now().minusWeeks(2));
        inscription.setStatut(StatutInscription.ACTIVE);
        classe.addInscription(inscription);

        ParcoursAssigne parcours = new ParcoursAssigne();
        parcours.setCertificationId(1L);
        parcours.setSubjectIds(List.of(1L, 2L));
        parcours.setDateAffectation(LocalDate.now().minusWeeks(1));
        parcours.setDateLimite(LocalDate.now().plusMonths(2));
        classe.addParcours(parcours);

        CommentaireFormateur commentaire = new CommentaireFormateur();
        commentaire.setFormateurId(2L);
        commentaire.setApprenantId(1L);
        commentaire.setFeedbackId(1L);
        commentaire.setContenu("Très bonne structure argumentative, poursuivre les exercices sur la fluidité.");
        commentaire.setDateCreation(LocalDateTime.now().minusDays(1));
        classe.addCommentaire(commentaire);

        classeRepository.save(classe);
    }
}
