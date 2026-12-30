package com.oraltrainer.contentservice.repository;

import com.oraltrainer.contentservice.entity.Exercice;
import com.oraltrainer.contentservice.entity.NiveauCECRL;
import com.oraltrainer.contentservice.entity.StatutPublication;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ExerciceRepository extends JpaRepository<Exercice, Long> {
    List<Exercice> findByNiveau(NiveauCECRL niveau);
    List<Exercice> findByStatut(StatutPublication statut);
}
