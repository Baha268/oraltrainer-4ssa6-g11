package com.oraltrainer.progressservice.repository;

import com.oraltrainer.progressservice.entity.Objectif;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ObjectifRepository extends JpaRepository<Objectif, Long> {
    List<Objectif> findByProgressionUserId(Long userId);
}
