package com.oraltrainer.simulationservice.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;
import com.oraltrainer.simulationservice.entity.Simulation;
import com.oraltrainer.simulationservice.entity.StatutSimulation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SimulationRepository extends JpaRepository<Simulation, Long> {

    /** Verrou : l'appel HTTP « étape terminée » et le message « feedback reçu » peuvent arriver en même temps. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Simulation s where s.id = :id")
    Optional<Simulation> findByIdForUpdate(@Param("id") Long id);

    long countBySubjectId(Long subjectId);
    List<Simulation> findByUserId(Long userId);
    List<Simulation> findByStatut(StatutSimulation statut);
    List<Simulation> findByUserIdAndStatut(Long userId, StatutSimulation statut);
}
