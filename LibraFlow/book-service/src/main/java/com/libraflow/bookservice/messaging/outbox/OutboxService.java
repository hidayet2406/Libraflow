package com.libraflow.bookservice.messaging.outbox;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.libraflow.bookservice.messaging.event.EventEnvelope;
import java.time.Clock;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class OutboxService {
    private final OutboxRepository repository;
    private final ObjectMapper mapper;
    private final Clock clock;
    private final String topic;

    public OutboxService(OutboxRepository repository, ObjectMapper mapper, Clock clock,
                         @Value("${app.kafka.topics.book-events}") String topic) {
        this.repository = repository;
        this.mapper = mapper;
        this.clock = clock;
        this.topic = topic;
    }

    public void publish(String eventType, UUID correlationId, Object payload) {
        UUID eventId = UUID.randomUUID();
        var envelope = new EventEnvelope(eventId, eventType, clock.instant(), correlationId, mapper.valueToTree(payload));
        try {
            repository.save(new OutboxEvent(eventId, eventType, topic, correlationId.toString(),
                    mapper.writeValueAsString(envelope), clock.instant()));
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Could not serialize event " + eventType, exception);
        }
    }
}
