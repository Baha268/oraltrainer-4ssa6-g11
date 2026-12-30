package com.oraltrainer.feedbackservice.clientfeign;

import com.oraltrainer.feedbackservice.dto.AnalyseVocaleDto;
import com.oraltrainer.feedbackservice.dto.TranscriptionDto;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

/**
 * Sans recording-service, aucun feedback ne peut être calculé : l'erreur 503 est explicite
 * et le message RabbitMQ sera rejoué.
 */
@Component
public class RecordingClientFallback implements FallbackFactory<RecordingClient> {

    @Override
    public RecordingClient create(Throwable cause) {
        FallbackSupport.rethrowBusinessErrors(cause);
        return new RecordingClient() {
            @Override
            public TranscriptionDto getTranscription(Long id) {
                throw FallbackSupport.unavailable("recording-service", cause);
            }

            @Override
            public AnalyseVocaleDto getAnalysis(Long id) {
                throw FallbackSupport.unavailable("recording-service", cause);
            }
        };
    }
}
