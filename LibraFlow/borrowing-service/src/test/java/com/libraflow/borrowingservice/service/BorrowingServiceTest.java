package com.libraflow.borrowingservice.service;

import com.libraflow.borrowingservice.client.BookServiceClient;
import com.libraflow.borrowingservice.client.UserServiceClient;
import com.libraflow.borrowingservice.entity.Borrowing;
import com.libraflow.borrowingservice.entity.BorrowingStatus;
import com.libraflow.borrowingservice.entity.BorrowSaga;
import com.libraflow.borrowingservice.entity.IdempotencyRecord;
import com.libraflow.borrowingservice.exception.IdempotencyConflictException;
import com.libraflow.borrowingservice.exception.InvalidBorrowingStateException;
import com.libraflow.borrowingservice.messaging.event.EventPayloads;
import com.libraflow.borrowingservice.messaging.outbox.OutboxService;
import com.libraflow.borrowingservice.repository.BorrowSagaRepository;
import com.libraflow.borrowingservice.repository.BorrowingRepository;
import com.libraflow.borrowingservice.repository.IdempotencyRecordRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BorrowingServiceTest {
    @Mock BorrowingRepository repository;
    @Mock BorrowSagaRepository sagas;
    @Mock UserServiceClient users;
    @Mock BookServiceClient books;
    @Mock OutboxService outbox;
    @Mock Clock clock;
    @Mock IdempotencyRecordRepository idempotencyRecords;

    @InjectMocks BorrowingService service;

    @Test
    void borrowVerifiesUserAndPersistsSagaAndCommandToOutbox() {
        when(clock.instant()).thenReturn(Instant.parse("2026-01-01T00:00:00Z"));
        UUID bookId = UUID.randomUUID();
        when(sagas.saveAndFlush(any(BorrowSaga.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var result = service.borrow("reader@example.com", "jwt-token", bookId);

        assertEquals(bookId, result.bookId());
        assertEquals("REQUESTED", result.status());
        verify(users).verifyActiveUser("reader@example.com", "jwt-token");
        verify(outbox).borrowRequested(result.requestId(),
                new EventPayloads.BorrowRequested(
                        result.requestId(), bookId, "reader@example.com"));
    }

    @Test
    void repeatedIdempotencyKeyReturnsOriginalRequestWithoutCreatingAnotherSaga() {
        Instant createdAt = Instant.parse("2026-01-01T00:00:00Z");
        UUID bookId = UUID.randomUUID();
        UUID requestId = UUID.randomUUID();
        when(idempotencyRecords.findByBorrowerEmailAndIdempotencyKey("reader@example.com", "same-key"))
                .thenReturn(Optional.of(new IdempotencyRecord("reader@example.com", "same-key", bookId,
                        requestId, createdAt)));

        var result = service.borrow("reader@example.com", "jwt-token", bookId, "same-key");

        assertEquals(requestId, result.requestId());
        assertEquals("REQUESTED", result.status());
        verify(users).verifyActiveUser("reader@example.com", "jwt-token");
        verify(sagas, never()).saveAndFlush(any(BorrowSaga.class));
        verify(outbox, never()).borrowRequested(any(), any());
    }

    @Test
    void reusingIdempotencyKeyForDifferentBookReturnsConflict() {
        Instant createdAt = Instant.parse("2026-01-01T00:00:00Z");
        UUID originalBookId = UUID.randomUUID();
        UUID differentBookId = UUID.randomUUID();
        when(idempotencyRecords.findByBorrowerEmailAndIdempotencyKey("reader@example.com", "same-key"))
                .thenReturn(Optional.of(new IdempotencyRecord("reader@example.com", "same-key", originalBookId,
                        UUID.randomUUID(), createdAt)));

        assertThrows(IdempotencyConflictException.class,
                () -> service.borrow("reader@example.com", "jwt-token", differentBookId, "same-key"));

        verify(sagas, never()).saveAndFlush(any(BorrowSaga.class));
        verify(outbox, never()).borrowRequested(any(), any());
    }

    @Test
    void returnMarksLoanReturnedAndReleasesCopy() {
        when(clock.instant()).thenReturn(Instant.parse("2026-01-02T00:00:00Z"));
        UUID borrowingId = UUID.randomUUID();
        Borrowing borrowing = new Borrowing(UUID.randomUUID(), "reader@example.com",
                Instant.parse("2026-01-01T00:00:00Z"), Instant.parse("2026-01-15T00:00:00Z"));
        when(repository.findByIdAndBorrowerEmailForUpdate(borrowingId, "reader@example.com"))
                .thenReturn(Optional.of(borrowing));
        when(repository.saveAndFlush(any(Borrowing.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = service.returnBook(borrowingId, "reader@example.com");

        assertEquals(BorrowingStatus.RETURNED, response.status());
        verify(books).release(borrowing.getBookId());
        verify(outbox).borrowingEvent(org.mockito.ArgumentMatchers.eq("BookReturned"),
                org.mockito.ArgumentMatchers.eq(borrowing.getId()), any());
    }

    @Test
    void returnedBorrowingCannotBeReturnedTwice() {
        UUID borrowingId = UUID.randomUUID();
        Borrowing borrowing = new Borrowing(UUID.randomUUID(), "reader@example.com",
                Instant.parse("2026-01-01T00:00:00Z"), Instant.parse("2026-01-15T00:00:00Z"));
        borrowing.markReturned(Instant.parse("2026-01-02T00:00:00Z"));
        when(repository.findByIdAndBorrowerEmailForUpdate(borrowingId, "reader@example.com"))
                .thenReturn(Optional.of(borrowing));

        assertThrows(InvalidBorrowingStateException.class,
                () -> service.returnBook(borrowingId, "reader@example.com"));

        verify(books, never()).release(any(UUID.class));
    }
}
