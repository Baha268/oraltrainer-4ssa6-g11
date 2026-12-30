package com.oraltrainer.recordingservice.service;

import com.oraltrainer.recordingservice.entity.AnalyseVocale;
import com.oraltrainer.recordingservice.entity.Transcription;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

public class AudioAnalyzerTest {

    private final AudioAnalyzer analyzer = new AudioAnalyzer();

    @Test
    void mesureLaHauteurEtLaPause() throws IOException {
        AudioAnalyzer.Resultat r = analyzer.analyser(voix(6, 200, 0, 1.0), null);
        assertThat(r.dureeSec()).isEqualTo(6);
        assertThat(r.analyse().getHauteurMoyenneHz()).isCloseTo(200, within(4.0));
        assertThat(r.analyse().getNbPauses()).isEqualTo(1);
        assertThat(r.analyse().getDureeMoyennePauseSec()).isCloseTo(1.0, within(0.1));
        assertThat(r.analyse().getScorePrononciation()).isNull();
    }

    @Test
    void uneVoixExpressiveEstMieuxNoteeQuUneVoixMonotone() throws IOException {
        AnalyseVocale monotone = analyzer.analyser(voix(5, 180, 0, 0), null).analyse();
        AnalyseVocale expressive = analyzer.analyser(voix(5, 180, 45, 0), null).analyse();
        assertThat(expressive.getScoreIntonation()).isGreaterThan(monotone.getScoreIntonation() + 5);
    }

    @Test
    void calculeLeDebitAvecLaTranscription() throws IOException {
        Transcription t = new Transcription();
        t.setTexte("un deux trois quatre cinq six sept huit neuf dix onze douze");
        t.setConfiance(0.8);
        AnalyseVocale a = analyzer.analyser(voix(6, 200, 20, 0), t).analyse();
        assertThat(a.getDebitMotsParMin()).isCloseTo(120, within(3.0));
        assertThat(a.getScorePrononciation().getScoreGlobal()).isEqualTo(16.0);
    }

    @Test
    void refuseLeSilenceEtLesFichiersIllisibles() throws IOException {
        byte[] silence = voix(3, 0, 0, 10);
        assertThatThrownBy(() -> analyzer.analyser(silence, null)).isInstanceOf(AnalyseImpossibleException.class).hasMessageContaining("Aucune voix");
        assertThatThrownBy(() -> analyzer.analyser(new byte[]{1, 2, 3}, null)).isInstanceOf(AnalyseImpossibleException.class).hasMessageContaining("WAV");
    }

    /** Voix simulée : harmoniques d'une fréquence qui varie, avec une coupure au milieu. */
    public static byte[] voix(double secondes, double hz, double variation, double pauseSec) throws IOException {
        int taux = 16000;
        int n = (int) (secondes * taux);
        byte[] pcm = new byte[n * 2];
        double phase = 0;
        for (int i = 0; i < n; i++) {
            double t = i / (double) taux;
            phase += 2 * Math.PI * (hz + variation * Math.sin(2 * Math.PI * t)) / taux;
            boolean pause = Math.abs(t - secondes / 2) < pauseSec / 2;
            double v = pause ? 0 : 0.3 * Math.sin(phase) + 0.15 * Math.sin(2 * phase) + 0.1 * Math.sin(3 * phase);
            short s = (short) (v * 32767);
            pcm[2 * i] = (byte) s;
            pcm[2 * i + 1] = (byte) (s >> 8);
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        AudioSystem.write(new AudioInputStream(new ByteArrayInputStream(pcm), new AudioFormat(taux, 16, 1, true, false), n), AudioFileFormat.Type.WAVE, out);
        return out.toByteArray();
    }
}
