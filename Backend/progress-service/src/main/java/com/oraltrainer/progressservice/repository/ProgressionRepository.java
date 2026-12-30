package com.oraltrainer.progressservice.repository;

import com.oraltrainer.progressservice.entity.Progression;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProgressionRepository extends JpaRepository<Progression, Long> {
    Optional<Progression> findByUserId(Long userId);
    boolean existsByUserId(Long userId);
    List<Progression> findByUserIdIn(List<Long> userIds);
}
