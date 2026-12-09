package com.oraltrainer.recordingservice.config;

import com.oraltrainer.recordingservice.entity.*;
import com.oraltrainer.recordingservice.repository.EnregistrementRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * Initialise deux enregistrements de démonstration (un analysé et un en échec) au démarrage.
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private final EnregistrementRepository repository;

    public DataInitializer(EnregistrementRepository repository) {
        this.repository = repository;
    }

    @Override
    public void run(String... args) {
        if (repository.count() > 0) {
            return;
        }

        Enregistrement analysed = new Enregistrement();
        analysed.setUserId(1L);
        analysed.setExerciseId(1L);
        analysed.setAudioRef("gridfs-demo-001");
        analysed.setDureeSec(95);
        analysed.setFormat("wav");
        analysed.setStatut(StatutTraitement.ANALYSE);
        analysed.setNbTentatives(1);
        analysed.setDateCreation(LocalDateTime.now().minusMinutes(15));

        Transcription t = new Transcription();
        t.setTexte("Selon moi, le télétravail améliore la flexibilité mais nécessite une bonne organisation.");
        t.setLangue("fr");
        t.setMoteur("whisper-large-v3");
        t.setConfiance(0.94);
        analysed.setTranscription(t);

        ScorePrononciation sp = new ScorePrononciation();
        sp.setScoreGlobal(15.5);
        sp.setDetailsParMot("[{\"mot\":\"télétravail\",\"score\":0.96},{\"mot\":\"organisation\",\"score\":0.91}]");

        AnalyseVocale av = new AnalyseVocale();
        av.setDebitMotsParMin(128.0);
        av.setNbPauses(4);
        av.setDureeMoyennePauseSec(0.65);
        av.setHauteurMoyenneHz(185.0);
        av.setVariationHauteur(28.5);
        av.setScoreFluidite(15.0);
        av.setScoreIntonation(14.5);
        av.setScorePrononciation(sp);
        analysed.setAnalyseVocale(av);
        repository.save(analysed);

        Enregistrement failed = new Enregistrement();
        failed.setUserId(1L);
        failed.setSimulationId(1L);
        failed.setEtapeId(2L);
        failed.setAudioRef("gridfs-demo-002");
        failed.setDureeSec(60);
        failed.setFormat("mp3");
        failed.setStatut(StatutTraitement.ECHEC);
        failed.setNbTentatives(1);
        failed.setDerniereErreur("Timeout du speech-engine lors de la transcription");
        failed.setDateCreation(LocalDateTime.now().minusMinutes(5));
        repository.save(failed);
    }
}
