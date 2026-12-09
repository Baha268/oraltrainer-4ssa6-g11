package com.oraltrainer.progressservice.config;

import com.oraltrainer.progressservice.entity.*;
import com.oraltrainer.progressservice.repository.ProgressionRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Initialise une progression complète avec historique, objectif, alerte et attestation.
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private final ProgressionRepository repository;

    public DataInitializer(ProgressionRepository repository) {
        this.repository = repository;
    }

    @Override
    public void run(String... args) {
        if (repository.count() > 0) {
            return;
        }

        Progression prog = new Progression();
        prog.setUserId(1L);
        prog.setNiveauActuel(NiveauCECRL.B2);
        prog.setTendance(Tendance.HAUSSE);
        prog.setDerniereActivite(LocalDateTime.now().minusMinutes(10));
        prog.setDateMaj(LocalDateTime.now());

        prog.addHistorique(history(Competence.PRONONCIATION, 15.5, NiveauCECRL.B2, SourceScore.EXERCICE, "evt-seed-1"));
        prog.addHistorique(history(Competence.FLUIDITE, 14.0, NiveauCECRL.B1, SourceScore.EXERCICE, "evt-seed-2"));
        prog.addHistorique(history(Competence.COHERENCE, 15.2, NiveauCECRL.B2, SourceScore.SIMULATION, "evt-seed-3"));

        Objectif goal = new Objectif();
        goal.setCompetence(Competence.FLUIDITE);
        goal.setNiveauCible(NiveauCECRL.B2);
        goal.setEcheance(LocalDate.now().plusMonths(1));
        goal.setPourcentageAtteint(78.0);
        goal.setStatut(StatutObjectif.EN_COURS);
        prog.addObjectif(goal);

        AlerteProgression alerte = new AlerteProgression();
        alerte.setType(TypeAlerte.STAGNATION);
        alerte.setMessage("Score de fluidité stable autour de 14/20 sur les 3 dernières tentatives");
        alerte.setFormateurId(2L);
        alerte.setTraitee(false);
        prog.addAlerte(alerte);

        Attestation att = new Attestation();
        att.setCertificationId(1L);
        att.setNiveau(NiveauCECRL.B2);
        att.setCodeVerification("ORAL-DELFB2-001");
        att.setDateEmission(LocalDateTime.now().minusDays(2));
        prog.addAttestation(att);

        repository.save(prog);
    }

    private HistoriqueScore history(Competence comp, double score, NiveauCECRL niveau, SourceScore source, String evtId) {
        HistoriqueScore h = new HistoriqueScore();
        h.setCompetence(comp);
        h.setScore(score);
        h.setNiveau(niveau);
        h.setSource(source);
        h.setSourceEventId(evtId);
        h.setDateMesure(LocalDateTime.now().minusDays(1));
        return h;
    }
}
