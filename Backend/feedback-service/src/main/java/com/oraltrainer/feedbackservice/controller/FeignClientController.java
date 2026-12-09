package com.oraltrainer.feedbackservice.controller;

import com.oraltrainer.feedbackservice.clientfeign.ContentClient;
import com.oraltrainer.feedbackservice.clientfeign.RecordingClient;
import com.oraltrainer.feedbackservice.dto.AnalyseVocaleDto;
import com.oraltrainer.feedbackservice.dto.ExerciceDto;
import com.oraltrainer.feedbackservice.dto.GrilleEvaluationDto;
import com.oraltrainer.feedbackservice.dto.TranscriptionDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(value = "/api/feedbacks/feign", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "OpenFeign Clients", description = "Appels directs aux méthodes OpenFeign (retour JSON)")
public class FeignClientController {

    private final RecordingClient recordingClient;
    private final ContentClient contentClient;

    public FeignClientController(RecordingClient recordingClient, ContentClient contentClient) {
        this.recordingClient = recordingClient;
        this.contentClient = contentClient;
    }

    @GetMapping("/recordings/{id}/transcription")
    @Operation(summary = "Appeler recording-service : récupérer la transcription en JSON via OpenFeign")
    public TranscriptionDto getTranscription(@PathVariable Long id) {
        return recordingClient.getTranscription(id);
    }

    @GetMapping("/recordings/{id}/analysis")
    @Operation(summary = "Appeler recording-service : récupérer l'analyse vocale en JSON via OpenFeign")
    public AnalyseVocaleDto getAnalysis(@PathVariable Long id) {
        return recordingClient.getAnalysis(id);
    }

    @GetMapping("/exercises/{id}")
    @Operation(summary = "Appeler content-service : récupérer un exercice en JSON via OpenFeign")
    public ExerciceDto getExercise(@PathVariable Long id) {
        return contentClient.getExerciseById(id);
    }

    @GetMapping("/rubrics/{id}")
    @Operation(summary = "Appeler content-service : récupérer une grille CECRL en JSON via OpenFeign")
    public GrilleEvaluationDto getRubric(@PathVariable Long id) {
        return contentClient.getRubricById(id);
    }
}
