package com.oraltrainer.progressservice.service;

import com.oraltrainer.progressservice.entity.Competence;
import com.oraltrainer.progressservice.entity.HistoriqueScore;
import com.oraltrainer.progressservice.entity.Objectif;
import com.oraltrainer.progressservice.entity.Progression;
import com.oraltrainer.progressservice.entity.StatutObjectif;
import com.oraltrainer.progressservice.entity.Tendance;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Recalcule niveau, tendance et objectifs après chaque nouvelle mesure.
 */
@Component
public class ProgressCalculator {

    /** Une compétence est jugée sur ses trois dernières mesures. */
    private static final int MESURES_RECENTES = 3;
    private static final double SEUIL_TENDANCE = 0.5;

    /** Renvoie l'écart moyen entre la dernière séance et les mesures précédentes des mêmes compétences. */
    public double recalculer(Progression progression) {
        Map<Competence, Double> moyennes = moyennesRecentes(progression);
        if (moyennes.isEmpty()) {
            return 0;
        }
        double moyenne = moyennes.values().stream().mapToDouble(Double::doubleValue).average().orElse(0);
        progression.setNiveauActuel(BaremeCecrl.niveau(moyenne));

        double ecart = ecartDerniereSeance(progression.getHistoriques());
        progression.setTendance(ecart >= SEUIL_TENDANCE ? Tendance.HAUSSE : ecart <= -SEUIL_TENDANCE ? Tendance.BAISSE : Tendance.STABLE);
        progression.getObjectifs().forEach(objectif -> mettreAJour(objectif, moyennes.get(objectif.getCompetence())));
        progression.setDateMaj(LocalDateTime.now());
        return ecart;
    }

    public Map<Competence, Double> moyennesRecentes(Progression progression) {
        Map<Competence, List<HistoriqueScore>> parCompetence = progression.getHistoriques().stream()
                .collect(Collectors.groupingBy(HistoriqueScore::getCompetence));
        Map<Competence, Double> moyennes = new EnumMap<>(Competence.class);
        parCompetence.forEach((competence, mesures) -> moyennes.put(competence, mesures.stream()
                .sorted(Comparator.comparing(HistoriqueScore::getDateMesure).reversed())
                .limit(MESURES_RECENTES)
                .mapToDouble(HistoriqueScore::getScore)
                .average()
                .orElse(0)));
        return moyennes;
    }

    /**
     * Les mesures d'un même feedback ont la même date : elles forment une séance. Chaque compétence est comparée
     * à ses propres mesures précédentes (trois au plus) : deux séances n'évaluent pas toujours les mêmes compétences.
     * 0 si aucune compétence de la dernière séance n'avait déjà été mesurée.
     */
    private double ecartDerniereSeance(List<HistoriqueScore> historiques) {
        LocalDateTime derniereSeance = historiques.stream().map(HistoriqueScore::getDateMesure)
                .max(Comparator.naturalOrder()).orElseThrow();
        return historiques.stream()
                .filter(mesure -> mesure.getDateMesure().equals(derniereSeance))
                .flatMapToDouble(mesure -> historiques.stream()
                        .filter(h -> h.getCompetence() == mesure.getCompetence() && h.getDateMesure().isBefore(derniereSeance))
                        .sorted(Comparator.comparing(HistoriqueScore::getDateMesure).reversed())
                        .limit(MESURES_RECENTES)
                        .mapToDouble(HistoriqueScore::getScore)
                        .average()
                        .stream()
                        .map(precedente -> mesure.getScore() - precedente))
                .average()
                .orElse(0);
    }

    private void mettreAJour(Objectif objectif, Double moyenne) {
        if (moyenne != null) {
            double pourcentage = Math.min(100, moyenne / BaremeCecrl.seuil(objectif.getNiveauCible()) * 100);
            objectif.setPourcentageAtteint(Math.round(pourcentage * 10.0) / 10.0);
        }
        if (objectif.getPourcentageAtteint() >= 100) {
            objectif.setStatut(StatutObjectif.ATTEINT);
        } else if (objectif.getEcheance() != null && objectif.getEcheance().isBefore(LocalDate.now())) {
            objectif.setStatut(StatutObjectif.EN_RETARD);
        } else {
            objectif.setStatut(StatutObjectif.EN_COURS);
        }
    }
}
