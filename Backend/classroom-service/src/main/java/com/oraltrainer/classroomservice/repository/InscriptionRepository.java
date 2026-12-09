package com.oraltrainer.classroomservice.repository;

import com.oraltrainer.classroomservice.entity.Inscription;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InscriptionRepository extends JpaRepository<Inscription, Long> {
    boolean existsByClasseIdAndApprenantId(Long classeId, Long apprenantId);
}
