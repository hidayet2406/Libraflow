package com.libraflow.borrowingservice.messaging.event;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

@Component
public class EventCodec {
    private final ObjectMapper mapper;

    public EventCodec(ObjectMapper mapper) { this.mapper = mapper; }

    public EventEnvelope decode(String json) {
        try {
            EventEnvelope envelope = mapper.readValue(json, EventEnvelope.class);
            if (envelope.eventId() == null || envelope.eventType() == null || envelope.timestamp() == null
                    || envelope.correlationId() == null || envelope.payload() == null) {
                throw new IllegalArgumentException("Event envelope is missing required fields");
            }
            return envelope;
        } catch (JsonProcessingException exception) {
            throw new IllegalArgumentException("Invalid event JSON", exception);
        }
    }

    public <T> T payload(EventEnvelope envelope, Class<T> type) {
        return mapper.convertValue(envelope.payload(), type);
    }
}
