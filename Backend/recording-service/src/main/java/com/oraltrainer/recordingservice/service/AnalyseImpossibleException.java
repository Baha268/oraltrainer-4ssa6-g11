package com.oraltrainer.recordingservice.service;

/**
 * L'audio reçu ne permet pas d'analyse (format non lisible, silence, durée trop courte).
 */
public class AnalyseImpossibleException extends RuntimeException {

    public AnalyseImpossibleException(String message) {
        super(message);
    }
}
