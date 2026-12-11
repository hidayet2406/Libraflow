package com.libraflow.borrowingservice.messaging.saga;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.libraflow.borrowingservice.entity.Borrowing;
import com.libraflow.borrowingservice.entity.BorrowSaga;
import com.libraflow.borrowingservice.entity.BorrowSagaStatus;
import com.libraflow.borrowingservice.entity.ProcessedEvent;
import com.libraflow.borrowingservice.messaging.event.EventCodec;
import com.libraflow.borrowingservice.messaging.event.EventEnvelope;
import com.libraflow.borrowingservice.messaging.event.EventPayloads;
import com.libraflow.borrowingservice.messaging.event.EventTypes;
import com.libraflow.borrowingservice.messaging.outbox.OutboxService;
import com.libraflow.borrowingservice.repository.BorrowingRepository;
import com.libraflow.borrowingservice.repository.BorrowSagaRepository;
import com.libraflow.borrowingservice.repository.ProcessedEventRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BookEventProcessorTest {
    private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");
    private final BorrowSagaRepository sagas = mock(BorrowSagaRepository.class);
    private final BorrowingRepository borrowings = mock(BorrowingRepository.class);
    private final ProcessedEventRepository processed = mock(ProcessedEventRepository.class);
    private final OutboxService outbox = mock(OutboxService.class);
    private final BookEventProcessor processor = new BookEventProcessor(sagas, borrowings, processed, outbox,
            new EventCodec(new ObjectMapper().findAndRegisterModules()),
            Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void reservedEventCreatesBorrowingAndPublishesBorrowedEvent() throws Exception {
        UUID bookId = UUID.randomUUID();
        BorrowSaga saga = new BorrowSaga(bookId, "reader@example.com", NOW);
        UUID eventId = UUID.randomUUID();
        when(processed.existsById(eventId)).thenReturn(false);
        when(sagas.findByIdForUpdate(saga.getId())).thenReturn(Optional.of(saga));
        when(borrowings.saveAndFlush(any(Borrowing.class))).thenAnswer(invocation -> invocation.getArgument(0));

        processor.process(eventJson(eventId, EventTypes.BOOK_RESERVED,
                new EventPayloads.ReservationResult(saga.getId(), bookId, "reader@example.com", null), saga.getId()));

        assertEquals(BorrowSagaStatus.BORROWED, saga.getStatus());
        verify(outbox).borrowingEvent(eq(EventTypes.BOOK_BORROWED), eq(saga.getId()), any());
        verify(processed).save(any(ProcessedEvent.class));
    }

    @Test
    void failedReservationMarksSagaRejected() throws Exception {
        UUID bookId = UUID.randomUUID();
        BorrowSaga saga = new BorrowSaga(bookId, "reader@example.com", NOW);
        UUID eventId = UUID.randomUUID();
        when(processed.existsById(eventId)).thenReturn(false);
        when(sagas.findByIdForUpdate(saga.getId())).thenReturn(Optional.of(saga));

        processor.process(eventJson(eventId, EventTypes.BOOK_RESERVATION_FAILED,
                new EventPayloads.ReservationResult(saga.getId(), bookId, "reader@example.com", "Out of stock"), saga.getId()));

        assertEquals(BorrowSagaStatus.REJECTED, saga.getStatus());
        assertEquals("Out of stock", saga.getFailureReason());
        verify(borrowings, never()).saveAndFlush(any());
    }

    @Test
    void lateReservationAfterRejectionRequestsCompensation() throws Exception {
        UUID bookId = UUID.randomUUID();
        BorrowSaga saga = new BorrowSaga(bookId, "reader@example.com", NOW);
        saga.reject("Earlier reservation failed", NOW);
        UUID eventId = UUID.randomUUID();
        when(processed.existsById(eventId)).thenReturn(false);
        when(sagas.findByIdForUpdate(saga.getId())).thenReturn(Optional.of(saga));

        processor.process(eventJson(eventId, EventTypes.BOOK_RESERVED,
                new EventPayloads.ReservationResult(saga.getId(), bookId, "reader@example.com", null), saga.getId()));

        assertEquals(BorrowSagaStatus.CANCELLATION_REQUESTED, saga.getStatus());
        verify(outbox).reservationCancelled(eq(saga.getId()), any());
        verify(borrowings, never()).saveAndFlush(any());
    }

    private String eventJson(UUID eventId, String type, Object payload, UUID correlationId) throws Exception {
        var mapper = new ObjectMapper().findAndRegisterModules();
        var envelope = new EventEnvelope(eventId, type, NOW, correlationId, mapper.valueToTree(payload));
        return mapper.writeValueAsString(envelope);
    }
}
