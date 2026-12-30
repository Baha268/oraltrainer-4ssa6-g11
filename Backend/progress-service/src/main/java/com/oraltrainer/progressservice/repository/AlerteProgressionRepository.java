package com.oraltrainer.progressservice.repository;

import com.oraltrainer.progressservice.entity.AlerteProgression;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AlerteProgressionRepository extends JpaRepository<AlerteProgression, Long> {
    List<AlerteProgression> findByProgressionUserId(Long userId);
    List<AlerteProgression> findByFormateurId(Long formateurId);
    List<AlerteProgression> findByTraitee(boolean traitee);
}
