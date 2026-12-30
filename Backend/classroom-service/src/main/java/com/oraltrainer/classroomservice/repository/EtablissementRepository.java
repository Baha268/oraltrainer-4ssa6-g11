package com.oraltrainer.classroomservice.repository;

import com.oraltrainer.classroomservice.entity.Etablissement;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EtablissementRepository extends JpaRepository<Etablissement, Long> {
}
