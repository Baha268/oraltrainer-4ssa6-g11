package com.oraltrainer.simulationservice.config;

import com.oraltrainer.simulationservice.entity.*;
import com.oraltrainer.simulationservice.repository.SimulationRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * Initialise deux simulations de démonstration (une terminée avec note et une créée).
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private final SimulationRepository repository;

    public DataInitializer(SimulationRepository repository) {
        this.repository = repository;
    }

    @Override
    public void run(String... args) {
        if (repository.count() > 0) {
            return;
        }

        Simulation done = new Simulation();
        done.setUserId(1L);
        done.setCertificationId(1L);
        done.setSubjectId(1L);
        done.setStatut(StatutSimulation.TERMINEE);
        done.setDateDebut(LocalDateTime.now().minusHours(2));
        done.setDateFin(LocalDateTime.now().minusHours(1));

        EtapeSimulation s1 = step(TypeEtape.PREPARATION, 1, 180, StatutEtape.TERMINEE, null);
        EtapeSimulation s2 = step(TypeEtape.MONOLOGUE, 2, 300, StatutEtape.TERMINEE, 1L);
        EtapeSimulation s3 = step(TypeEtape.INTERACTION, 3, 420, StatutEtape.TERMINEE, 2L);

        RelanceExaminateur r1 = new RelanceExaminateur();
        r1.setOrdre(1);
        r1.setQuestion("Comment concilier le télétravail avec la cohésion d'équipe à long terme ?");
        r1.setDateEmission(LocalDateTime.now().minusMinutes(75));
        s3.addRelance(r1);

        RelanceExaminateur r2 = new RelanceExaminateur();
        r2.setOrdre(2);
        r2.setQuestion("Pensez-vous que tous les métiers peuvent s'adapter à ce modèle ?");
        r2.setDateEmission(LocalDateTime.now().minusMinutes(70));
        s3.addRelance(r2);

        done.addEtape(s1);
        done.addEtape(s2);
        done.addEtape(s3);

        NoteEstimee note = new NoteEstimee();
        note.setScoreGlobal(15.2);
        note.setNiveauEstime(NiveauCECRL.B2);
        note.setDetailParCritere("{\"PRONONCIATION\":15.5,\"FLUIDITE\":15.0,\"COHERENCE\":15.0}");
        note.setDateCalcul(LocalDateTime.now().minusHours(1));
        done.setNoteEstimee(note);
        repository.save(done);

        Simulation created = new Simulation();
        created.setUserId(1L);
        created.setCertificationId(2L);
        created.setSubjectId(2L);
        created.setStatut(StatutSimulation.CREEE);
        created.addEtape(step(TypeEtape.PREPARATION, 1, 180, StatutEtape.EN_ATTENTE, null));
        created.addEtape(step(TypeEtape.MONOLOGUE, 2, 300, StatutEtape.EN_ATTENTE, null));
        created.addEtape(step(TypeEtape.INTERACTION, 3, 420, StatutEtape.EN_ATTENTE, null));
        repository.save(created);
    }

    private EtapeSimulation step(TypeEtape type, int ordre, int duree, StatutEtape statut, Long recId) {
        EtapeSimulation step = new EtapeSimulation();
        step.setType(type);
        step.setOrdre(ordre);
        step.setDureeMaxSec(duree);
        step.setStatut(statut);
        step.setRecordingId(recId);
        return step;
    }
}
