package com.libraflow.notificationservice.messaging.relay;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.libraflow.notificationservice.messaging.event.EventEnvelope;
import com.libraflow.notificationservice.messaging.event.NotificationMessage;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class BorrowingEventRelay {
    private final ObjectMapper mapper;
    private final RabbitTemplate rabbit;
    private final String exchange;
    private final String borrowedKey;
    private final String returnedKey;

    public BorrowingEventRelay(ObjectMapper mapper, RabbitTemplate rabbit,
            @Value("${app.rabbitmq.exchange}") String exchange,
            @Value("${app.rabbitmq.routing-keys.borrowed}") String borrowedKey,
            @Value("${app.rabbitmq.routing-keys.returned}") String returnedKey) {
        this.mapper = mapper; this.rabbit = rabbit; this.exchange = exchange;
        this.borrowedKey = borrowedKey; this.returnedKey = returnedKey;
    }

    @KafkaListener(topics = "${app.kafka.borrowing-events-topic}")
    public void onBorrowingEvent(String json) throws Exception {
        EventEnvelope event = mapper.readValue(json, EventEnvelope.class);
        String routingKey = switch (event.eventType()) {
            case "BookBorrowed" -> borrowedKey;
            case "BookReturned" -> returnedKey;
            default -> null;
        };
        if (routingKey == null) return;
        String recipient = event.payload().path("borrowerEmail").asText("");
        if (recipient.isBlank()) throw new IllegalArgumentException("Borrowing event has no recipient");
        NotificationMessage message = new NotificationMessage(event.eventId(), event.eventType(), event.timestamp(),
                event.correlationId(), recipient,
                event.payload().hasNonNull("bookId") ? java.util.UUID.fromString(event.payload().get("bookId").asText()) : null,
                event.payload().hasNonNull("borrowingId") ? java.util.UUID.fromString(event.payload().get("borrowingId").asText()) : null);
        rabbit.convertAndSend(exchange, routingKey, mapper.writeValueAsString(message));
    }
}
