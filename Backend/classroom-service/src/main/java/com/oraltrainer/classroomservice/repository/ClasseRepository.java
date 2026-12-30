package com.oraltrainer.classroomservice.repository;

import com.oraltrainer.classroomservice.entity.Classe;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ClasseRepository extends JpaRepository<Classe, Long> {
    List<Classe> findByEtablissementId(Long establishmentId);
    List<Classe> findByFormateurId(Long formateurId);
    List<Classe> findDistinctByInscriptionsApprenantId(Long apprenantId);
}
