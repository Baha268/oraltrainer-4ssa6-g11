package com.oraltrainer.feedbackservice.dto;

import com.oraltrainer.feedbackservice.entity.Feedback;

/**
 * DTO agrégeant un feedback avec les données de recording-service et content-service.
 */
public class FeedbackContextDto {

    private Feedback feedback;
    private TranscriptionDto transcription;
    private AnalyseVocaleDto analyseVocale;
    private ExerciceDto exercice;
    private GrilleEvaluationDto grille;

    public FeedbackContextDto() {}

    public FeedbackContextDto(
            Feedback feedback,
            TranscriptionDto transcription,
            AnalyseVocaleDto analyseVocale,
            ExerciceDto exercice,
            GrilleEvaluationDto grille
    ) {
        this.feedback = feedback;
        this.transcription = transcription;
        this.analyseVocale = analyseVocale;
        this.exercice = exercice;
        this.grille = grille;
    }

    public Feedback getFeedback() { return feedback; }
    public void setFeedback(Feedback feedback) { this.feedback = feedback; }

    public TranscriptionDto getTranscription() { return transcription; }
    public void setTranscription(TranscriptionDto transcription) { this.transcription = transcription; }

    public AnalyseVocaleDto getAnalyseVocale() { return analyseVocale; }
    public void setAnalyseVocale(AnalyseVocaleDto analyseVocale) { this.analyseVocale = analyseVocale; }

    public ExerciceDto getExercice() { return exercice; }
    public void setExercice(ExerciceDto exercice) { this.exercice = exercice; }

    public GrilleEvaluationDto getGrille() { return grille; }
    public void setGrille(GrilleEvaluationDto grille) { this.grille = grille; }

    /** Vrai lorsqu'au moins un service distant n'a pas répondu. */
    private boolean donneesPartielles;

    public boolean isDonneesPartielles() { return donneesPartielles; }
    public void setDonneesPartielles(boolean donneesPartielles) { this.donneesPartielles = donneesPartielles; }
}
