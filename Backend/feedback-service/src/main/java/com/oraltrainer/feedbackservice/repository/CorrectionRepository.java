package com.oraltrainer.feedbackservice.repository;

import com.oraltrainer.feedbackservice.entity.Correction;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CorrectionRepository extends JpaRepository<Correction, Long> {
}
