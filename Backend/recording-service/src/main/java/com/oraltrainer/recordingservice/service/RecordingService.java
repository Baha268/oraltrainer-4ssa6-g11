package com.oraltrainer.recordingservice.service;

import com.oraltrainer.recordingservice.dto.EnregistrementUpdateRequest;
import com.oraltrainer.recordingservice.clientfeign.SimulationClient;
import com.oraltrainer.recordingservice.dto.StepStatusDto;
import com.oraltrainer.recordingservice.entity.*;
import com.oraltrainer.recordingservice.exception.ResourceNotFoundException;
import com.oraltrainer.recordingservice.producer.RecordingProducer;
import com.oraltrainer.recordingservice.repository.EnregistrementRepository;
import com.oraltrainer.recordingservice.repository.FichierAudioRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Service métier de gestion des enregistrements audio, transcriptions, analyses vocales et relances.
 */
@Service
@Transactional
public class RecordingService {

    /** Valeur distribuée par le Config Server (recording-service.properties). */
    @Value("${oraltrain.recording.max-relances:3}")
    private int maxRelances;

    private final EnregistrementRepository enregistrementRepository;
    private final FichierAudioRepository fichierAudioRepository;
    private final SimulationClient simulationClient;
    private final RecordingProducer recordingProducer;
    private final AudioAnalyzer audioAnalyzer;

    public RecordingService(
            EnregistrementRepository enregistrementRepository,
            FichierAudioRepository fichierAudioRepository,
            SimulationClient simulationClient,
            RecordingProducer recordingProducer,
            AudioAnalyzer audioAnalyzer
    ) {
        this.enregistrementRepository = enregistrementRepository;
        this.fichierAudioRepository = fichierAudioRepository;
        this.simulationClient = simulationClient;
        this.recordingProducer = recordingProducer;
        this.audioAnalyzer = audioAnalyzer;
    }

    @Transactional(readOnly = true)
    public StepStatusDto checkSimulationStep(Long simulationId, Long stepId) {
        return simulationClient.getStepStatus(simulationId, stepId);
    }

    @Transactional(readOnly = true)
    public List<Enregistrement> findAll(Long userId, StatutTraitement statut) {
        if (userId != null && statut != null) {
            return enregistrementRepository.findByUserIdAndStatut(userId, statut);
        }
        if (userId != null) {
            return enregistrementRepository.findByUserId(userId);
        }
        if (statut != null) {
            return enregistrementRepository.findByStatut(statut);
        }
        return enregistrementRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Enregistrement findById(Long id) {
        return enregistrementRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Enregistrement introuvable : id=" + id));
    }

    public Enregistrement create(Enregistrement recording) {
        validateContext(recording.getExerciseId(), recording.getSimulationId(), recording.getEtapeId());
        verifySimulationStepIfApplicable(recording.getSimulationId(), recording.getEtapeId());
        if (recording.getAudioRef() == null || recording.getAudioRef().isBlank()) {
            recording.setAudioRef("audio-" + UUID.randomUUID());
        }
        if (recording.getStatut() == null) {
            recording.setStatut(StatutTraitement.RECU);
        }
        if (recording.getDateCreation() == null) {
            recording.setDateCreation(LocalDateTime.now());
        }
        return enregistrementRepository.save(recording);
    }

    public Enregistrement uploadAudio(
            Long userId,
            Long exerciseId,
            Long simulationId,
            Long etapeId,
            int dureeSec,
            Transcription transcription,
            MultipartFile file
    ) {
        if (file.isEmpty()) {
            throw new IllegalArgumentException("Le fichier audio est vide");
        }
        if (file.getContentType() == null || !file.getContentType().toLowerCase().startsWith("audio/")) {
            throw new IllegalArgumentException("Seuls les fichiers audio sont acceptés (reçu : " + file.getContentType() + ")");
        }
        validateContext(exerciseId, simulationId, etapeId);
        verifySimulationStepIfApplicable(simulationId, etapeId);
        Enregistrement rec = new Enregistrement();
        rec.setUserId(userId);
        rec.setExerciseId(exerciseId);
        rec.setSimulationId(simulationId);
        rec.setEtapeId(etapeId);
        rec.setDureeSec(dureeSec);
        rec.setFormat(extractFormat(file.getOriginalFilename()));
        rec.setStatut(StatutTraitement.RECU);
        rec.setDateCreation(LocalDateTime.now());
        rec = enregistrementRepository.save(rec);

        FichierAudio audio = new FichierAudio();
        audio.setEnregistrementId(rec.getId());
        audio.setMimeType(file.getContentType());
        audio.setTaille(file.getSize());
        try {
            audio.setContenu(file.getBytes());
        } catch (IOException ex) {
            throw new IllegalArgumentException("Impossible de lire le fichier audio : " + ex.getMessage());
        }
        audio = fichierAudioRepository.save(audio);

        rec.setAudioRef(audio.getId());
        if (transcription != null && transcription.getTexte() != null && !transcription.getTexte().isBlank()) {
            rec.setTranscription(transcription);
        }
        return analyserAudio(rec, audio);
    }

    @Transactional(readOnly = true)
    public FichierAudio getAudio(Long id) {
        findById(id);
        return fichierAudioRepository.findFirstByEnregistrementId(id)
                .orElseThrow(() -> new ResourceNotFoundException("Aucun fichier audio stocké pour l'enregistrement id=" + id));
    }

    /** Réussite : recording.analysed déclenche le feedback. Échec : recording.failed prévient l'apprenant. */
    private Enregistrement analyserAudio(Enregistrement rec, FichierAudio audio) {
        try {
            AudioAnalyzer.Resultat resultat = audioAnalyzer.analyser(audio.getContenu(), rec.getTranscription());
            rec.setDureeSec(resultat.dureeSec());
            applyAnalysis(rec, resultat.analyse());
            rec.setDerniereErreur(null);
            rec.setStatut(StatutTraitement.ANALYSE);
            Enregistrement saved = enregistrementRepository.save(rec);
            publishAnalysed(saved);
            return saved;
        } catch (AnalyseImpossibleException ex) {
            rec.setStatut(StatutTraitement.ECHEC);
            rec.setDerniereErreur(ex.getMessage());
            Enregistrement saved = enregistrementRepository.save(rec);
            recordingProducer.publishRecordingFailed(saved.getId(), saved.getUserId(), saved.getDerniereErreur());
            return saved;
        }
    }

    private void publishAnalysed(Enregistrement rec) {
        recordingProducer.publishRecordingAnalysed(
                rec.getId(), rec.getUserId(), rec.getExerciseId(), rec.getSimulationId(), rec.getEtapeId());
    }

    public Enregistrement update(Long id, EnregistrementUpdateRequest updated) {
        Enregistrement existing = findById(id);
        StatutTraitement previous = existing.getStatut();
        existing.setUserId(updated.userId());
        if (updated.exerciseId() != null) {
            existing.setExerciseId(updated.exerciseId());
        }
        if (updated.simulationId() != null) {
            existing.setSimulationId(updated.simulationId());
        }
        if (updated.etapeId() != null) {
            existing.setEtapeId(updated.etapeId());
        }
        validateContext(existing.getExerciseId(), existing.getSimulationId(), existing.getEtapeId());
        if (updated.dureeSec() != null) {
            existing.setDureeSec(updated.dureeSec());
        }
        if (updated.format() != null) {
            existing.setFormat(updated.format());
        }
        if (updated.derniereErreur() != null) {
            existing.setDerniereErreur(updated.derniereErreur());
        }
        if (updated.statut() != null) {
            if (updated.statut() == StatutTraitement.ANALYSE && existing.getAnalyseVocale() == null) {
                throw new IllegalStateException("Le statut ANALYSE exige une analyse vocale : utilisez PUT /api/recordings/" + id + "/analysis");
            }
            existing.setStatut(updated.statut());
        }
        Enregistrement saved = enregistrementRepository.save(existing);
        // Un événement par changement de statut : une simple modification ne relance pas la chaîne
        if (saved.getStatut() != previous) {
            if (saved.getStatut() == StatutTraitement.ECHEC) {
                recordingProducer.publishRecordingFailed(saved.getId(), saved.getUserId(), saved.getDerniereErreur());
            } else if (saved.getStatut() == StatutTraitement.ANALYSE) {
                publishAnalysed(saved);
            }
        }
        return saved;
    }

    public void delete(Long id) {
        Enregistrement existing = findById(id);
        fichierAudioRepository.deleteByEnregistrementId(id);
        enregistrementRepository.delete(existing);
    }

    @Transactional(readOnly = true)
    public Transcription getTranscription(Long id) {
        Transcription t = findById(id).getTranscription();
        if (t == null) {
            throw new ResourceNotFoundException("Aucune transcription disponible pour l'enregistrement id=" + id);
        }
        return t;
    }

    public Transcription upsertTranscription(Long id, Transcription input) {
        Enregistrement rec = findById(id);
        Transcription target = rec.getTranscription();
        if (target == null) {
            target = new Transcription();
        }
        target.setTexte(input.getTexte());
        target.setLangue(input.getLangue());
        target.setMoteur(input.getMoteur());
        target.setConfiance(input.getConfiance());
        rec.setTranscription(target);
        if (rec.getStatut() == StatutTraitement.RECU) {
            rec.setStatut(StatutTraitement.EN_ANALYSE);
        }
        return enregistrementRepository.save(rec).getTranscription();
    }

    @Transactional(readOnly = true)
    public AnalyseVocale getAnalysis(Long id) {
        AnalyseVocale a = findById(id).getAnalyseVocale();
        if (a == null) {
            throw new ResourceNotFoundException("Aucune analyse vocale disponible pour l'enregistrement id=" + id);
        }
        return a;
    }

    public AnalyseVocale upsertAnalysis(Long id, AnalyseVocale input) {
        Enregistrement rec = findById(id);
        applyAnalysis(rec, input);
        rec.setStatut(StatutTraitement.ANALYSE);
        Enregistrement saved = enregistrementRepository.save(rec);
        publishAnalysed(saved);
        return saved.getAnalyseVocale();
    }

    private void applyAnalysis(Enregistrement rec, AnalyseVocale input) {
        AnalyseVocale target = rec.getAnalyseVocale();
        if (target == null) {
            target = new AnalyseVocale();
        }
        target.setDebitMotsParMin(input.getDebitMotsParMin());
        target.setNbPauses(input.getNbPauses());
        target.setDureeMoyennePauseSec(input.getDureeMoyennePauseSec());
        target.setHauteurMoyenneHz(input.getHauteurMoyenneHz());
        target.setVariationHauteur(input.getVariationHauteur());
        target.setScoreFluidite(input.getScoreFluidite());
        target.setScoreIntonation(input.getScoreIntonation());
        if (input.getScorePrononciation() != null) {
            ScorePrononciation sp = target.getScorePrononciation() != null
                    ? target.getScorePrononciation()
                    : new ScorePrononciation();
            sp.setScoreGlobal(input.getScorePrononciation().getScoreGlobal());
            sp.setDetailsParMot(input.getScorePrononciation().getDetailsParMot());
            target.setScorePrononciation(sp);
        }
        rec.setAnalyseVocale(target);
    }

    public Enregistrement retry(Long id) {
        Enregistrement rec = findById(id);
        if (rec.getStatut() != StatutTraitement.ECHEC) {
            throw new IllegalStateException("La relance n'est possible qu'à l'état ECHEC (statut actuel : " + rec.getStatut() + ")");
        }
        if (rec.getNbTentatives() >= maxRelances) {
            throw new IllegalStateException("Nombre maximal de tentatives atteint (" + maxRelances + ") : alerte administrateur requise");
        }
        rec.setNbTentatives(rec.getNbTentatives() + 1);
        rec.setDerniereErreur(null);
        Optional<FichierAudio> audio = fichierAudioRepository.findFirstByEnregistrementId(id);
        if (audio.isPresent()) {
            return analyserAudio(rec, audio.get());
        }
        // Enregistrement déclaré sans fichier : il attend une transcription et une analyse envoyées par l'API
        rec.setStatut(StatutTraitement.EN_TRANSCRIPTION);
        return enregistrementRepository.save(rec);
    }

    private void verifySimulationStepIfApplicable(Long simulationId, Long etapeId) {
        if (simulationId != null && etapeId != null) {
            StepStatusDto status = simulationClient.getStepStatus(simulationId, etapeId);
            if (!status.isRecordingAllowed()) {
                throw new IllegalStateException(
                        "L'étape de simulation n'est pas active pour l'enregistrement audio (statut="
                                + status.getStatut() + ", type=" + status.getType() + ")"
                );
            }
        }
    }

    private void validateContext(Long exerciseId, Long simulationId, Long etapeId) {
        boolean hasExercise = exerciseId != null;
        boolean hasSimulationStep = simulationId != null && etapeId != null;
        if (!hasExercise && !hasSimulationStep) {
            throw new IllegalArgumentException(
                    "Un enregistrement doit porter soit un exerciseId, soit un couple simulationId + etapeId"
            );
        }
    }

    private String extractFormat(String filename) {
        if (filename != null && filename.contains(".")) {
            return filename.substring(filename.lastIndexOf('.') + 1).toLowerCase();
        }
        return "wav";
    }
}
