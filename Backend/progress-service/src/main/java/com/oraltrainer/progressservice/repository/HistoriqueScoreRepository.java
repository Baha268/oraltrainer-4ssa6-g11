package com.oraltrainer.progressservice.repository;

import com.oraltrainer.progressservice.entity.HistoriqueScore;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HistoriqueScoreRepository extends JpaRepository<HistoriqueScore, Long> {
    boolean existsBySourceEventId(String sourceEventId);

    boolean existsByFeedbackId(Long feedbackId);
}
