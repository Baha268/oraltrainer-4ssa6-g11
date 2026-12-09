package com.oraltrainer.recordingservice.entity;

/**
 * Cycle de vie du traitement audio d'un enregistrement.
 */
public enum StatutTraitement {
    RECU, EN_TRANSCRIPTION, EN_ANALYSE, ANALYSE, ECHEC
}
