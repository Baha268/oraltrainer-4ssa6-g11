package com.oraltrainer.feedbackservice.clientfeign;

import com.oraltrainer.feedbackservice.dto.AnalyseVocaleDto;
import com.oraltrainer.feedbackservice.dto.TranscriptionDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * Client OpenFeign pour lire la transcription et l'analyse vocale depuis recording-service.
 */
@FeignClient(name = "recording-service", fallbackFactory = RecordingClientFallback.class)
public interface RecordingClient {

    @GetMapping("/api/recordings/{id}/transcription")
    TranscriptionDto getTranscription(@PathVariable("id") Long id);

    @GetMapping("/api/recordings/{id}/analysis")
    AnalyseVocaleDto getAnalysis(@PathVariable("id") Long id);
}
