package com.libraflow.borrowingservice.messaging.saga;

import com.libraflow.borrowingservice.entity.Borrowing;
import com.libraflow.borrowingservice.entity.BorrowSagaStatus;
import com.libraflow.borrowingservice.entity.ProcessedEvent;
import com.libraflow.borrowingservice.exception.BorrowSagaNotFoundException;
import com.libraflow.borrowingservice.messaging.event.EventCodec;
import com.libraflow.borrowingservice.messaging.event.EventEnvelope;
import com.libraflow.borrowingservice.messaging.event.EventPayloads;
import com.libraflow.borrowingservice.messaging.event.EventTypes;
import com.libraflow.borrowingservice.messaging.outbox.OutboxService;
import com.libraflow.borrowingservice.repository.BorrowingRepository;
import com.libraflow.borrowingservice.repository.BorrowSagaRepository;
import com.libraflow.borrowingservice.repository.ProcessedEventRepository;
import java.time.Clock;
import java.time.Duration;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BookEventProcessor {
    private static final Duration LOAN_PERIOD = Duration.ofDays(14);

    private final BorrowSagaRepository sagas;
    private final BorrowingRepository borrowings;
    private final ProcessedEventRepository processedEvents;
    private final OutboxService outbox;
    private final EventCodec codec;
    private final Clock clock;

    public BookEventProcessor(BorrowSagaRepository sagas, BorrowingRepository borrowings,
                              ProcessedEventRepository processedEvents, OutboxService outbox,
                              EventCodec codec, Clock clock) {
        this.sagas = sagas;
        this.borrowings = borrowings;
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
            case EventTypes.BOOK_RESERVED -> onReserved(event);
            case EventTypes.BOOK_RESERVATION_FAILED -> onReservationFailed(event);
            case EventTypes.BOOK_RESERVATION_RELEASED -> onReservationReleased(event);
            default -> throw new IllegalArgumentException("Unsupported book event: " + event.eventType());
        }
        processedEvents.save(new ProcessedEvent(event.eventId(), event.eventType(), clock.instant()));
    }

    @Transactional
    public void compensateDeadLetter(String json) {
        EventEnvelope event = codec.decode(json);
        if (processedEvents.existsById(event.eventId())) return;
        if (!EventTypes.BOOK_RESERVED.equals(event.eventType())) {
            processedEvents.save(new ProcessedEvent(event.eventId(), "DeadLetter:" + event.eventType(), clock.instant()));
            return;
        }
        var result = codec.payload(event, EventPayloads.ReservationResult.class);
        var saga = sagas.findByIdForUpdate(result.sagaId())
                .orElseThrow(() -> new BorrowSagaNotFoundException(result.sagaId()));
        if (saga.getStatus() == BorrowSagaStatus.BORROWED
                || saga.getStatus() == BorrowSagaStatus.CANCELLED
                || saga.getStatus() == BorrowSagaStatus.CANCELLATION_REQUESTED) {
            processedEvents.save(new ProcessedEvent(event.eventId(), "DeadLetter:" + event.eventType(), clock.instant()));
            return;
        }
        saga.requestCancellation("Borrowing record could not be committed after book reservation", clock.instant());
        sagas.save(saga);
        outbox.reservationCancelled(saga.getId(), new EventPayloads.ReservationCancelled(saga.getId(), saga.getBookId(),
                saga.getFailureReason()));
        processedEvents.save(new ProcessedEvent(event.eventId(), "DeadLetter:" + event.eventType(), clock.instant()));
    }

    private void onReserved(EventEnvelope event) {
        var result = codec.payload(event, EventPayloads.ReservationResult.class);
        var saga = sagas.findByIdForUpdate(result.sagaId())
                .orElseThrow(() -> new BorrowSagaNotFoundException(result.sagaId()));
        if (saga.getStatus() == BorrowSagaStatus.REQUESTED) {
            var now = clock.instant();
            Borrowing borrowing = borrowings.saveAndFlush(new Borrowing(saga.getBookId(), saga.getBorrowerEmail(),
                    now, now.plus(LOAN_PERIOD)));
            saga.borrowed(borrowing.getId(), now);
            sagas.save(saga);
            outbox.borrowingEvent(EventTypes.BOOK_BORROWED, saga.getId(),
                    new EventPayloads.Borrowed(saga.getId(), borrowing.getId(), saga.getBookId(), saga.getBorrowerEmail()));
        } else if (saga.getStatus() != BorrowSagaStatus.BORROWED) {
            saga.requestCancellation("Reservation completed after the borrowing request was rejected", clock.instant());
            sagas.save(saga);
            outbox.reservationCancelled(saga.getId(), new EventPayloads.ReservationCancelled(saga.getId(), saga.getBookId(),
                    saga.getFailureReason()));
        }
    }

    private void onReservationFailed(EventEnvelope event) {
        var result = codec.payload(event, EventPayloads.ReservationResult.class);
        var saga = sagas.findByIdForUpdate(result.sagaId())
                .orElseThrow(() -> new BorrowSagaNotFoundException(result.sagaId()));
        if (saga.getStatus() == BorrowSagaStatus.REQUESTED) {
            saga.reject(result.reason(), clock.instant());
            sagas.save(saga);
        }
    }

    private void onReservationReleased(EventEnvelope event) {
        var result = codec.payload(event, EventPayloads.ReservationResult.class);
        var saga = sagas.findByIdForUpdate(result.sagaId())
                .orElseThrow(() -> new BorrowSagaNotFoundException(result.sagaId()));
        if (saga.getStatus() == BorrowSagaStatus.CANCELLATION_REQUESTED) {
            saga.cancel(clock.instant());
            sagas.save(saga);
        }
    }
}
