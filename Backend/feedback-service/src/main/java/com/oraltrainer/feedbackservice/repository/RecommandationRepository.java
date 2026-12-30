package com.oraltrainer.feedbackservice.repository;

import com.oraltrainer.feedbackservice.entity.Recommandation;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RecommandationRepository extends JpaRepository<Recommandation, Long> {
}
