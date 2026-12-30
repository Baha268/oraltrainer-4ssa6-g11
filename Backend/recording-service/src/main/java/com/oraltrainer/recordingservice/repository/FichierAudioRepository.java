package com.oraltrainer.recordingservice.repository;

import java.util.Optional;
import com.oraltrainer.recordingservice.entity.FichierAudio;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FichierAudioRepository extends JpaRepository<FichierAudio, String> {

    Optional<FichierAudio> findFirstByEnregistrementId(Long enregistrementId);

    void deleteByEnregistrementId(Long enregistrementId);
}
