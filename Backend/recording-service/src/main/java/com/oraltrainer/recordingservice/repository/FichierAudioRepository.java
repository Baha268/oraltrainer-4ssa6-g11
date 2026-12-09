package com.oraltrainer.recordingservice.repository;

import com.oraltrainer.recordingservice.entity.FichierAudio;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FichierAudioRepository extends JpaRepository<FichierAudio, String> {
}
