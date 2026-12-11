package com.libraflow.bookservice.messaging.saga;

import com.libraflow.bookservice.messaging.event.BorrowingEvents;
import com.libraflow.bookservice.messaging.event.EventCodec;
import com.libraflow.bookservice.messaging.event.EventEnvelope;
import com.libraflow.bookservice.messaging.event.EventTypes;
import com.libraflow.bookservice.messaging.idempotency.ProcessedEvent;
import com.libraflow.bookservice.messaging.idempotency.ProcessedEventRepository;
import com.libraflow.bookservice.messaging.outbox.OutboxService;
import com.libraflow.bookservice.repository.BookRepository;
import java.time.Clock;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BorrowSagaProcessor {
    private final BookRepository books;
    private final ProcessedEventRepository processedEvents;
    private final OutboxService outbox;
    private final EventCodec codec;
    private final Clock clock;

    public BorrowSagaProcessor(BookRepository books, ProcessedEventRepository processedEvents,
                               OutboxService outbox, EventCodec codec, Clock clock) {
        this.books = books;
        this.processedEvents = processedEvents;
        this.outbox = outbox;
        this.codec = codec;
        this.clock = clock;
    }

    @Transactional
    public void process(String json) {
        EventEnvelope event = codec.decode(json);
        if (processedEvents.existsById(event.eventId())) return;
        switch (event.eventType()) {
            case EventTypes.BOOK_BORROW_REQUESTED -> reserve(event);
            case EventTypes.BOOK_RESERVATION_CANCELLED -> cancel(event);
            default -> throw new IllegalArgumentException("Unsupported borrowing command: " + event.eventType());
        }
        processedEvents.save(new ProcessedEvent(event.eventId(), event.eventType(), clock.instant()));
    }

    private void reserve(EventEnvelope event) {
        var request = codec.payload(event, BorrowingEvents.BorrowRequested.class);
        int reserved = books.reserveCopy(request.bookId());
        if (reserved == 1) {
            outbox.publish(EventTypes.BOOK_RESERVED, event.correlationId(),
                    new BorrowingEvents.ReservationResult(request.sagaId(), request.bookId(), request.borrowerEmail(), null));
        } else {
            String reason = books.existsById(request.bookId()) ? "Book has no available copies" : "Book not found";
            outbox.publish(EventTypes.BOOK_RESERVATION_FAILED, event.correlationId(),
                    new BorrowingEvents.ReservationResult(request.sagaId(), request.bookId(), request.borrowerEmail(), reason));
        }
    }

    private void cancel(EventEnvelope event) {
        var request = codec.payload(event, BorrowingEvents.ReservationCancelled.class);
        int released = books.releaseCopy(request.bookId());
        String reason = released == 1 || books.existsById(request.bookId())
                ? null : "Book no longer exists; reservation cannot be released";
        outbox.publish(EventTypes.BOOK_RESERVATION_RELEASED, event.correlationId(),
                new BorrowingEvents.ReservationResult(request.sagaId(), request.bookId(), null, reason));
    }
}
