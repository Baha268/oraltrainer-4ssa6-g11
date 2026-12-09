package com.oraltrainer.contentservice.repository;

import com.oraltrainer.contentservice.entity.StatutPublication;
import com.oraltrainer.contentservice.entity.SujetOral;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SujetOralRepository extends JpaRepository<SujetOral, Long> {
    List<SujetOral> findByCertificationId(Long certificationId);
    List<SujetOral> findByStatut(StatutPublication statut);
    List<SujetOral> findByCertificationIdAndStatut(Long certificationId, StatutPublication statut);
}
