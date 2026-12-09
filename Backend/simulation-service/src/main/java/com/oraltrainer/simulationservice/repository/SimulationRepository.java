package com.oraltrainer.simulationservice.repository;

import com.oraltrainer.simulationservice.entity.Simulation;
import com.oraltrainer.simulationservice.entity.StatutSimulation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SimulationRepository extends JpaRepository<Simulation, Long> {
    List<Simulation> findByUserId(Long userId);
    List<Simulation> findByStatut(StatutSimulation statut);
    List<Simulation> findByUserIdAndStatut(Long userId, StatutSimulation statut);
}
