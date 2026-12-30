package com.oraltrainer.recordingservice.service;

import com.oraltrainer.recordingservice.entity.AnalyseVocale;
import com.oraltrainer.recordingservice.entity.ScorePrononciation;
import com.oraltrainer.recordingservice.entity.Transcription;
import org.springframework.stereotype.Component;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.UnsupportedAudioFileException;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Analyse acoustique d'un fichier WAV, sans service externe :
 * 1. énergie par trame de 20 ms : sépare la parole du silence, donc les pauses ;
 * 2. autocorrélation : hauteur de la voix (Hz) et sa variation, donc l'intonation ;
 * 3. débit en mots par minute à partir de la transcription, si elle est fournie.
 * Les notes sont sur 20 et restent des indicateurs d'entraînement, pas une certification.
 */
@Component
public class AudioAnalyzer {

    private static final double FRAME_SEC = 0.02;
    private static final double MIN_PAUSE_SEC = 0.30;
    private static final double MIN_SPEECH_SEC = 1.0;
    private static final int MIN_PITCH_HZ = 70;
    private static final int MAX_PITCH_HZ = 400;

    public record Resultat(int dureeSec, AnalyseVocale analyse) {}

    public Resultat analyser(byte[] wav, Transcription transcription) {
        Signal signal = lireWav(wav);
        double[] energie = energieParTrame(signal);
        boolean[] parole = detecterParole(energie);

        int debut = premiere(parole);
        int fin = derniere(parole);
        double dureeParole = compter(parole) * FRAME_SEC;
        if (debut < 0 || dureeParole < MIN_SPEECH_SEC) {
            throw new AnalyseImpossibleException("Aucune voix détectée : parlez plus près du micro pendant quelques secondes.");
        }

        List<Double> pauses = mesurerPauses(parole, debut, fin);
        double totalPauses = pauses.stream().mapToDouble(Double::doubleValue).sum();
        double dureeUtile = (fin - debut + 1) * FRAME_SEC;
        double partDePauses = totalPauses / dureeUtile;
        double debit = compterMots(transcription) / (dureeUtile / 60.0);
        double[] hauteurs = mesurerHauteurs(signal, parole);
        double hauteurMoyenne = moyenne(hauteurs);
        double variation = ecartType(hauteurs, hauteurMoyenne);

        AnalyseVocale analyse = new AnalyseVocale();
        analyse.setDebitMotsParMin(arrondir(debit));
        analyse.setNbPauses(pauses.size());
        analyse.setDureeMoyennePauseSec(pauses.isEmpty() ? 0 : arrondir(totalPauses / pauses.size()));
        analyse.setHauteurMoyenneHz(arrondir(hauteurMoyenne));
        analyse.setVariationHauteur(arrondir(variation));
        analyse.setScoreFluidite(noteFluidite(partDePauses, debit));
        analyse.setScoreIntonation(noteIntonation(hauteurMoyenne, variation));
        if (transcription != null && transcription.getConfiance() > 0) {
            // Confiance du moteur de reconnaissance : une diction claire est mieux reconnue
            ScorePrononciation prononciation = new ScorePrononciation();
            prononciation.setScoreGlobal(borner(transcription.getConfiance() * 20, 4, 18.5));
            analyse.setScorePrononciation(prononciation);
        }
        return new Resultat((int) Math.round(signal.dureeSec()), analyse);
    }

    /** 18/20 jusqu'à 15 % de silence, puis baisse ; débit naturel attendu entre 100 et 180 mots/min. */
    static double noteFluidite(double partDePauses, double debit) {
        double note = 18 - Math.max(0, partDePauses - 0.15) * 30;
        if (debit > 0) {
            double ecart = debit < 100 ? 100 - debit : Math.max(0, debit - 180);
            note -= Math.min(6, ecart / 10);
        }
        return borner(note, 3, 18);
    }

    /** Une voix monotone varie de moins de 5 % autour de sa hauteur moyenne, une voix expressive de 15 à 25 %. */
    static double noteIntonation(double hauteurMoyenne, double variation) {
        if (hauteurMoyenne <= 0) {
            return 5;
        }
        return borner(6 + (variation / hauteurMoyenne) * 60, 5, 18);
    }

    private record Signal(double[] echantillons, double frequence) {
        double dureeSec() { return echantillons.length / frequence; }
    }

    private Signal lireWav(byte[] wav) {
        try (AudioInputStream source = AudioSystem.getAudioInputStream(new ByteArrayInputStream(wav))) {
            AudioFormat f = source.getFormat();
            AudioFormat pcm = new AudioFormat(AudioFormat.Encoding.PCM_SIGNED, f.getSampleRate(), 16,
                    f.getChannels(), f.getChannels() * 2, f.getSampleRate(), false);
            try (AudioInputStream converted = AudioSystem.getAudioInputStream(pcm, source)) {
                return versMono(converted.readAllBytes(), f.getChannels(), f.getSampleRate());
            }
        } catch (UnsupportedAudioFileException | IOException | IllegalArgumentException ex) {
            throw new AnalyseImpossibleException("Format audio non lisible : envoyez un fichier WAV.");
        }
    }

    /** Mélange les canaux et réduit à 16 kHz au plus, suffisant pour la voix. */
    private Signal versMono(byte[] data, int canaux, float frequence) {
        int pas = Math.max(1, (int) Math.floor(frequence / 16000));
        int trames = data.length / (2 * canaux);
        double[] mono = new double[trames / pas];
        for (int i = 0; i < mono.length; i++) {
            double somme = 0;
            for (int k = 0; k < pas; k++) {
                for (int c = 0; c < canaux; c++) {
                    int index = ((i * pas + k) * canaux + c) * 2;
                    somme += (short) ((data[index + 1] << 8) | (data[index] & 0xff));
                }
            }
            mono[i] = somme / (pas * canaux * 32768.0);
        }
        return new Signal(mono, frequence / pas);
    }

    private double[] energieParTrame(Signal signal) {
        int taille = (int) (signal.frequence() * FRAME_SEC);
        double[] energie = new double[signal.echantillons().length / taille];
        for (int i = 0; i < energie.length; i++) {
            double somme = 0;
            for (int k = 0; k < taille; k++) {
                double v = signal.echantillons()[i * taille + k];
                somme += v * v;
            }
            energie[i] = Math.sqrt(somme / taille);
        }
        return energie;
    }

    /** Seuil adapté au volume du micro : 12 % du niveau fort, jamais sous le bruit de fond absolu. */
    private boolean[] detecterParole(double[] energie) {
        boolean[] parole = new boolean[energie.length];
        if (energie.length == 0) {
            return parole;
        }
        double[] triee = energie.clone();
        Arrays.sort(triee);
        double niveauFort = triee[(int) ((triee.length - 1) * 0.95)];
        double seuil = Math.max(0.005, niveauFort * 0.12);
        for (int i = 0; i < energie.length; i++) {
            parole[i] = energie[i] > seuil;
        }
        return parole;
    }

    private List<Double> mesurerPauses(boolean[] parole, int debut, int fin) {
        List<Double> pauses = new ArrayList<>();
        int silence = 0;
        for (int i = debut; i <= fin; i++) {
            if (!parole[i]) {
                silence++;
                continue;
            }
            if (silence * FRAME_SEC >= MIN_PAUSE_SEC) {
                pauses.add(silence * FRAME_SEC);
            }
            silence = 0;
        }
        return pauses;
    }

    /** Pour chaque fenêtre de 40 ms de parole, cherche la période qui ressemble le plus à elle-même. */
    private double[] mesurerHauteurs(Signal signal, boolean[] parole) {
        int trame = (int) (signal.frequence() * FRAME_SEC);
        int fenetre = trame * 2;
        int minLag = (int) (signal.frequence() / MAX_PITCH_HZ);
        int maxLag = (int) (signal.frequence() / MIN_PITCH_HZ);
        double[] x = signal.echantillons();
        List<Double> hauteurs = new ArrayList<>();
        for (int t = 0; t + 1 < parole.length; t += 2) {
            int depart = t * trame;
            if (!parole[t] || !parole[t + 1] || depart + fenetre + maxLag >= x.length) {
                continue;
            }
            double[] correlation = new double[maxLag + 2];
            double meilleure = 0;
            for (int lag = minLag; lag <= maxLag; lag++) {
                double produit = 0;
                double e1 = 0;
                double e2 = 0;
                for (int i = depart; i < depart + fenetre; i++) {
                    produit += x[i] * x[i + lag];
                    e1 += x[i] * x[i];
                    e2 += x[i + lag] * x[i + lag];
                }
                correlation[lag] = produit / (Math.sqrt(e1 * e2) + 1e-12);
                meilleure = Math.max(meilleure, correlation[lag]);
            }
            if (meilleure < 0.6) {
                continue;
            }
            // Premier pic proche du maximum : évite de choisir un multiple de la période réelle
            for (int lag = minLag + 1; lag <= maxLag; lag++) {
                if (correlation[lag] >= 0.9 * meilleure && correlation[lag] >= correlation[lag - 1] && correlation[lag] >= correlation[lag + 1]) {
                    hauteurs.add(signal.frequence() / lag);
                    break;
                }
            }
        }
        return hauteurs.stream().mapToDouble(Double::doubleValue).toArray();
    }

    private int compterMots(Transcription transcription) {
        if (transcription == null || transcription.getTexte() == null || transcription.getTexte().isBlank()) {
            return 0;
        }
        return transcription.getTexte().trim().split("\\s+").length;
    }

    private static int premiere(boolean[] v) {
        for (int i = 0; i < v.length; i++) if (v[i]) return i;
        return -1;
    }

    private static int derniere(boolean[] v) {
        for (int i = v.length - 1; i >= 0; i--) if (v[i]) return i;
        return -1;
    }

    private static int compter(boolean[] v) {
        int n = 0;
        for (boolean b : v) if (b) n++;
        return n;
    }

    private static double moyenne(double[] v) {
        return Arrays.stream(v).average().orElse(0);
    }

    private static double ecartType(double[] v, double moyenne) {
        return Math.sqrt(Arrays.stream(v).map(x -> (x - moyenne) * (x - moyenne)).average().orElse(0));
    }

    private static double borner(double v, double min, double max) {
        return arrondir(Math.max(min, Math.min(max, v)));
    }

    private static double arrondir(double v) {
        return Math.round(v * 10.0) / 10.0;
    }
}
