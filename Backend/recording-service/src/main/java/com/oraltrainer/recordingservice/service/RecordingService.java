package com.oraltrainer.recordingservice.service;

import com.oraltrainer.recordingservice.clientfeign.SimulationClient;
import com.oraltrainer.recordingservice.dto.StepStatusDto;
import com.oraltrainer.recordingservice.entity.*;
import com.oraltrainer.recordingservice.exception.ResourceNotFoundException;
import com.oraltrainer.recordingservice.producer.RecordingProducer;
import com.oraltrainer.recordingservice.repository.EnregistrementRepository;
import com.oraltrainer.recordingservice.repository.FichierAudioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Service métier de gestion des enregistrements audio, transcriptions, analyses vocales et relances.
 */
@Service
@Transactional
public class RecordingService {

    private static final int MAX_RETRIES = 3;

    private final EnregistrementRepository enregistrementRepository;
    private final FichierAudioRepository fichierAudioRepository;
    private final SimulationClient simulationClient;
    private final RecordingProducer recordingProducer;

    public RecordingService(
            EnregistrementRepository enregistrementRepository,
            FichierAudioRepository fichierAudioRepository,
            SimulationClient simulationClient,
            RecordingProducer recordingProducer
    ) {
        this.enregistrementRepository = enregistrementRepository;
        this.fichierAudioRepository = fichierAudioRepository;
        this.simulationClient = simulationClient;
        this.recordingProducer = recordingProducer;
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
            recording.setAudioRef("gridfs-" + UUID.randomUUID());
        }
        if (recording.getStatut() == null) {
            recording.setStatut(StatutTraitement.RECU);
        }
        if (recording.getDateCreation() == null) {
            recording.setDateCreation(LocalDateTime.now());
        }
        recording.setTranscription(recording.getTranscription());
        recording.setAnalyseVocale(recording.getAnalyseVocale());
        return enregistrementRepository.save(recording);
    }

    public Enregistrement uploadAudio(
            Long userId,
            Long exerciseId,
            Long simulationId,
            Long etapeId,
            int dureeSec,
            MultipartFile file
    ) {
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
        audio.setMimeType(file.getContentType() != null ? file.getContentType() : "audio/wav");
        audio.setTaille(file.getSize());
        try {
            audio.setContenu(file.getBytes());
        } catch (IOException ex) {
            throw new IllegalArgumentException("Impossible de lire le fichier audio : " + ex.getMessage());
        }
        audio = fichierAudioRepository.save(audio);

        rec.setAudioRef(audio.getId());
        return enregistrementRepository.save(rec);
    }

    public Enregistrement update(Long id, Enregistrement updated) {
        Enregistrement existing = findById(id);
        validateContext(updated.getExerciseId(), updated.getSimulationId(), updated.getEtapeId());
        existing.setUserId(updated.getUserId());
        existing.setExerciseId(updated.getExerciseId());
        existing.setSimulationId(updated.getSimulationId());
        existing.setEtapeId(updated.getEtapeId());
        existing.setDureeSec(updated.getDureeSec());
        if (updated.getFormat() != null) {
            existing.setFormat(updated.getFormat());
        }
        if (updated.getStatut() != null) {
            existing.setStatut(updated.getStatut());
        }
        existing.setDerniereErreur(updated.getDerniereErreur());
        Enregistrement saved = enregistrementRepository.save(existing);
        if (saved.getStatut() == StatutTraitement.ECHEC) {
            recordingProducer.publishRecordingFailed(saved.getId(), saved.getUserId(), saved.getDerniereErreur());
        } else if (saved.getStatut() == StatutTraitement.ANALYSE) {
            recordingProducer.publishRecordingAnalysed(saved.getId(), saved.getUserId(), saved.getExerciseId(), saved.getSimulationId(), saved.getEtapeId());
        }
        return saved;
    }

    public void delete(Long id) {
        Enregistrement existing = findById(id);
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
        rec.setStatut(StatutTraitement.ANALYSE);
        Enregistrement saved = enregistrementRepository.save(rec);
        recordingProducer.publishRecordingAnalysed(saved.getId(), saved.getUserId(), saved.getExerciseId(), saved.getSimulationId(), saved.getEtapeId());
        return saved.getAnalyseVocale();
    }

    public Enregistrement retry(Long id) {
        Enregistrement rec = findById(id);
        if (rec.getStatut() != StatutTraitement.ECHEC) {
            throw new IllegalStateException("La relance n'est possible qu'à l'état ECHEC (statut actuel : " + rec.getStatut() + ")");
        }
        if (rec.getNbTentatives() >= MAX_RETRIES) {
            throw new IllegalStateException("Nombre maximal de tentatives atteint (" + MAX_RETRIES + ") : alerte administrateur requise");
        }
        rec.setNbTentatives(rec.getNbTentatives() + 1);
        rec.setStatut(StatutTraitement.EN_TRANSCRIPTION);
        rec.setDerniereErreur(null);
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
