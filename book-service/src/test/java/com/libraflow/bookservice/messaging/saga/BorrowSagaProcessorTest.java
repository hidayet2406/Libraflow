package com.libraflow.bookservice.messaging.saga;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.libraflow.bookservice.messaging.event.BorrowingEvents;
import com.libraflow.bookservice.messaging.event.EventCodec;
import com.libraflow.bookservice.messaging.event.EventEnvelope;
import com.libraflow.bookservice.messaging.event.EventTypes;
import com.libraflow.bookservice.messaging.idempotency.ProcessedEventRepository;
import com.libraflow.bookservice.messaging.outbox.OutboxService;
import com.libraflow.bookservice.repository.BookRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.concurrent.TimeUnit;
import java.util.Map;
import java.util.UUID;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.utils.KafkaTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verifyNoInteractions;

@EmbeddedKafka(partitions = 3, topics = "library.test.events.v1")
class BorrowSagaProcessorTest {
    @Test
    void publishesAndConsumesJsonEventsWithKafka(EmbeddedKafkaBroker broker) throws Exception {
        Map<String, Object> producerProperties = KafkaTestUtils.producerProps(broker);
        producerProperties.put("key.serializer", StringSerializer.class);
        producerProperties.put("value.serializer", StringSerializer.class);
        var producerFactory = new DefaultKafkaProducerFactory<String, String>(producerProperties);
        var template = new KafkaTemplate<>(producerFactory);
        var eventId = UUID.randomUUID();
        ObjectMapper mapper = new ObjectMapper().findAndRegisterModules();
        String json = mapper.writeValueAsString(new EventEnvelope(eventId, EventTypes.BOOK_RESERVED,
                Instant.parse("2026-01-01T00:00:00Z"), UUID.randomUUID(),
                mapper.valueToTree(Map.of("bookId", UUID.randomUUID().toString()))));

        template.send("library.test.events.v1", "saga-1", json).get(10, TimeUnit.SECONDS);
        var consumer = KafkaTestUtils.consumerProps("book-event-test", "true", broker);
        consumer.put("auto.offset.reset", "earliest");
        try (var consumerFactory = new org.springframework.kafka.core.DefaultKafkaConsumerFactory<String, String>(
                consumer, new StringDeserializer(), new StringDeserializer()).createConsumer()) {
            broker.consumeFromAnEmbeddedTopic(consumerFactory, "library.test.events.v1");
            var record = consumerFactory.poll(java.time.Duration.ofSeconds(10)).iterator().next();
            EventEnvelope decoded = mapper.readValue(record.value(), EventEnvelope.class);
            assertEquals(eventId, decoded.eventId());
            assertEquals(EventTypes.BOOK_RESERVED, decoded.eventType());
        } finally {
            producerFactory.destroy();
        }
    }

    @Test
    void ignoresDuplicateCommandAndDoesNotReserveTwice() throws Exception {
        BookRepository books = mock(BookRepository.class);
        ProcessedEventRepository processed = mock(ProcessedEventRepository.class);
        OutboxService outbox = mock(OutboxService.class);
        UUID eventId = UUID.randomUUID();
        String json = commandJson(eventId, EventTypes.BOOK_BORROW_REQUESTED,
                new BorrowingEvents.BorrowRequested(UUID.randomUUID(), UUID.randomUUID(), "reader@example.com"));
        when(processed.existsById(eventId)).thenReturn(true);
        var processor = new BorrowSagaProcessor(books, processed, outbox,
                new EventCodec(new ObjectMapper().findAndRegisterModules()),
                Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC));

        processor.process(json);

        verify(books, never()).reserveCopy(any());
        verifyNoInteractions(outbox);
    }

    private String commandJson(UUID eventId, String type, Object payload) throws Exception {
        var mapper = new ObjectMapper().findAndRegisterModules();
        return mapper.writeValueAsString(new EventEnvelope(eventId, type, Instant.parse("2026-01-01T00:00:00Z"),
                UUID.randomUUID(), mapper.valueToTree(payload)));
    }
}
