package com.oraltrainer.recordingservice.controller;

import com.oraltrainer.recordingservice.dto.StepStatusDto;
import com.oraltrainer.recordingservice.entity.*;
import com.oraltrainer.recordingservice.service.RecordingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/recordings")
@Tag(name = "Enregistrements Audio", description = "CRUD des enregistrements, upload audio, transcription, analyse vocale et relance")
public class RecordingController {

    private final RecordingService recordingService;

    public RecordingController(RecordingService recordingService) {
        this.recordingService = recordingService;
    }

    @GetMapping
    @Operation(summary = "Lister les enregistrements (filtres optionnels userId, statut)")
    public List<Enregistrement> findAll(
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) StatutTraitement statut
    ) {
        return recordingService.findAll(userId, statut);
    }

    @GetMapping(value = "/check-step", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Vérifier via OpenFeign si une étape de simulation accepte un enregistrement audio")
    public StepStatusDto checkStep(
            @RequestParam Long simulationId,
            @RequestParam Long stepId
    ) {
        return recordingService.checkSimulationStep(simulationId, stepId);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Récupérer un enregistrement par ID")
    public Enregistrement findById(@PathVariable Long id) {
        return recordingService.findById(id);
    }

    @PostMapping
    @Operation(summary = "Créer un enregistrement (JSON)")
    public ResponseEntity<Enregistrement> create(@Valid @RequestBody Enregistrement enregistrement) {
        return ResponseEntity.status(HttpStatus.CREATED).body(recordingService.create(enregistrement));
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Déposer un fichier audio multipart et créer l'enregistrement")
    public ResponseEntity<Enregistrement> upload(
            @RequestParam Long userId,
            @RequestParam(required = false) Long exerciseId,
            @RequestParam(required = false) Long simulationId,
            @RequestParam(required = false) Long etapeId,
            @RequestParam(defaultValue = "0") int dureeSec,
            @RequestPart MultipartFile audio
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(recordingService.uploadAudio(userId, exerciseId, simulationId, etapeId, dureeSec, audio));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Mettre à jour les métadonnées d'un enregistrement")
    public Enregistrement update(@PathVariable Long id, @Valid @RequestBody Enregistrement enregistrement) {
        return recordingService.update(id, enregistrement);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer un enregistrement")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        recordingService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/transcription")
    @Operation(summary = "Consulter la transcription d'un enregistrement")
    public Transcription getTranscription(@PathVariable Long id) {
        return recordingService.getTranscription(id);
    }

    @PutMapping("/{id}/transcription")
    @Operation(summary = "Enregistrer ou mettre à jour la transcription")
    public Transcription upsertTranscription(@PathVariable Long id, @RequestBody Transcription transcription) {
        return recordingService.upsertTranscription(id, transcription);
    }

    @GetMapping("/{id}/analysis")
    @Operation(summary = "Consulter l'analyse vocale et le score de prononciation")
    public AnalyseVocale getAnalysis(@PathVariable Long id) {
        return recordingService.getAnalysis(id);
    }

    @PutMapping("/{id}/analysis")
    @Operation(summary = "Enregistrer ou mettre à jour l'analyse vocale")
    public AnalyseVocale upsertAnalysis(@PathVariable Long id, @RequestBody AnalyseVocale analyse) {
        return recordingService.upsertAnalysis(id, analyse);
    }

    @PostMapping("/{id}/retry")
    @Operation(summary = "Relancer le traitement d'un enregistrement en échec (max 3 tentatives)")
    public Enregistrement retry(@PathVariable Long id) {
        return recordingService.retry(id);
    }
}
