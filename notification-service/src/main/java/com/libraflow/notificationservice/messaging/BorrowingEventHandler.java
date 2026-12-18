package com.libraflow.notificationservice.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.libraflow.notificationservice.entity.NotificationRecord;
import com.libraflow.notificationservice.messaging.event.EmailMessage;
import com.libraflow.notificationservice.messaging.event.EventEnvelope;
import com.libraflow.notificationservice.repository.NotificationRecordRepository;
import java.time.Clock;
import java.util.UUID;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class BorrowingEventHandler {
    private final ObjectMapper mapper;
    private final RabbitTemplate rabbit;
    private final NotificationRecordRepository records;
    private final Clock clock;
    private final String emailExchange;
    private final String emailRoutingKey;

    public BorrowingEventHandler(ObjectMapper mapper, RabbitTemplate rabbit,
                                 NotificationRecordRepository records, Clock clock,
                                 @Value("${app.email.exchange}") String emailExchange,
                                 @Value("${app.email.routing-key}") String emailRoutingKey) {
        this.mapper = mapper;
        this.rabbit = rabbit;
        this.records = records;
        this.clock = clock;
        this.emailExchange = emailExchange;
        this.emailRoutingKey = emailRoutingKey;
    }

    @KafkaListener(topics = "${app.kafka.borrowing-events-topic}")
    @Transactional(rollbackFor = Exception.class)
    public void onBorrowingEvent(String json) throws Exception {
        EventEnvelope event = mapper.readValue(json, EventEnvelope.class);
        String action = switch (event.eventType()) {
            case "BookBorrowed" -> "borrowed";
            case "BookReturned" -> "returned";
            default -> null;
        };
        if (action == null) return;

        if (records.existsById(event.eventId())) return;

        String recipient = event.payload().path("borrowerEmail").asText("");
        if (recipient.isBlank()) throw new IllegalArgumentException("Borrowing event has no recipient");

        UUID bookId = event.payload().hasNonNull("bookId")
                ? UUID.fromString(event.payload().get("bookId").asText()) : null;
        UUID borrowingId = event.payload().hasNonNull("borrowingId")
                ? UUID.fromString(event.payload().get("borrowingId").asText()) : null;

        NotificationRecord record = new NotificationRecord(event.eventId(), event.eventType(), recipient,
                bookId, borrowingId, clock.instant());
        record.markQueued();
        records.saveAndFlush(record);

        String subject = "LibraFlow | Book " + action;
        String body = "Your book (ID: " + bookId + ") was " + action + ". Borrowing ID: " + borrowingId;
        EmailMessage email = new EmailMessage(event.eventId(), recipient, subject, body,
                event.eventType(), bookId, borrowingId);
        rabbit.convertAndSend(emailExchange, emailRoutingKey, mapper.writeValueAsString(email));
    }
}
