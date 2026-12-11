package com.libraflow.borrowingservice.messaging.outbox;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.libraflow.borrowingservice.entity.OutboxEvent;
import com.libraflow.borrowingservice.messaging.event.EventEnvelope;
import com.libraflow.borrowingservice.messaging.event.EventTypes;
import com.libraflow.borrowingservice.repository.OutboxRepository;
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
    private final String borrowingCommandsTopic;
    private final String borrowingEventsTopic;

    public OutboxService(OutboxRepository repository, ObjectMapper mapper, Clock clock,
                         @Value("${app.kafka.topics.borrowing-commands}") String borrowingCommandsTopic,
                         @Value("${app.kafka.topics.borrowing-events}") String borrowingEventsTopic) {
        this.repository = repository;
        this.mapper = mapper;
        this.clock = clock;
        this.borrowingCommandsTopic = borrowingCommandsTopic;
        this.borrowingEventsTopic = borrowingEventsTopic;
    }

    public void borrowRequested(UUID sagaId, Object payload) {
        enqueue(EventTypes.BOOK_BORROW_REQUESTED, borrowingCommandsTopic, sagaId, payload);
    }

    public void reservationCancelled(UUID sagaId, Object payload) {
        enqueue(EventTypes.BOOK_RESERVATION_CANCELLED, borrowingCommandsTopic, sagaId, payload);
    }

    public void borrowingEvent(String eventType, UUID correlationId, Object payload) {
        enqueue(eventType, borrowingEventsTopic, correlationId, payload);
    }

    private void enqueue(String eventType, String topic, UUID key, Object payload) {
        UUID eventId = UUID.randomUUID();
        var envelope = new EventEnvelope(eventId, eventType, clock.instant(), key, mapper.valueToTree(payload));
        try {
            repository.save(new OutboxEvent(eventId, eventType, topic, key.toString(), mapper.writeValueAsString(envelope), clock.instant()));
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Could not serialize event " + eventType, exception);
        }
    }
}
