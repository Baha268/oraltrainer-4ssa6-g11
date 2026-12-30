package com.oraltrainer.userservice.repository;

import com.oraltrainer.userservice.entity.Utilisateur;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UtilisateurRepository extends JpaRepository<Utilisateur, Long> {
    Optional<Utilisateur> findByKeycloakId(String keycloakId);
    Optional<Utilisateur> findByEmail(String email);
    boolean existsByKeycloakId(String keycloakId);
    boolean existsByEmail(String email);
}
