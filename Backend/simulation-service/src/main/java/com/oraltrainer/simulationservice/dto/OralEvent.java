package com.oraltrainer.simulationservice.dto;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Enveloppe JSON commune des événements RabbitMQ (Section 5.2 - Dossier de Conception v2).
 */
public class OralEvent {

    private String eventId;
    private String eventType;
    private int version = 1;
    private String occurredAt;
    private String producer;
    private Long userId;
    private Map<String, Object> payload;

    public OralEvent() {}

    public static OralEvent of(String eventType, String producer, Long userId, Map<String, Object> payload) {
        OralEvent evt = new OralEvent();
        evt.setEventId(UUID.randomUUID().toString());
        evt.setEventType(eventType);
        evt.setVersion(1);
        evt.setOccurredAt(Instant.now().toString());
        evt.setProducer(producer);
        evt.setUserId(userId);
        evt.setPayload(payload);
        return evt;
    }

    public String getEventId() { return eventId; }
    public void setEventId(String eventId) { this.eventId = eventId; }

    public String getEventType() { return eventType; }
    public void setEventType(String eventType) { this.eventType = eventType; }

    public int getVersion() { return version; }
    public void setVersion(int version) { this.version = version; }

    public String getOccurredAt() { return occurredAt; }
    public void setOccurredAt(String occurredAt) { this.occurredAt = occurredAt; }

    public String getProducer() { return producer; }
    public void setProducer(String producer) { this.producer = producer; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public Map<String, Object> getPayload() { return payload; }
    public void setPayload(Map<String, Object> payload) { this.payload = payload; }
}
