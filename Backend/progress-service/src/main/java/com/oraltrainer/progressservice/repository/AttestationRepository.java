package com.oraltrainer.progressservice.repository;

import com.oraltrainer.progressservice.entity.Attestation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AttestationRepository extends JpaRepository<Attestation, Long> {
    List<Attestation> findByProgressionUserId(Long userId);
    Optional<Attestation> findByCodeVerification(String codeVerification);
}
