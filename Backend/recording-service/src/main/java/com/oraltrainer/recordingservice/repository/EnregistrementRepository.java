package com.oraltrainer.recordingservice.repository;

import com.oraltrainer.recordingservice.entity.Enregistrement;
import com.oraltrainer.recordingservice.entity.StatutTraitement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EnregistrementRepository extends JpaRepository<Enregistrement, Long> {
    List<Enregistrement> findByUserId(Long userId);
    List<Enregistrement> findByStatut(StatutTraitement statut);
    List<Enregistrement> findByUserIdAndStatut(Long userId, StatutTraitement statut);
}
