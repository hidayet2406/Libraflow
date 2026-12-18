package com.libraflow.borrowingservice.service;

import com.libraflow.borrowingservice.dto.BorrowingDtos.BorrowRequestResponse;
import com.libraflow.borrowingservice.dto.BorrowingDtos.BorrowingResponse;
import com.libraflow.borrowingservice.client.BookServiceClient;
import com.libraflow.borrowingservice.client.UserServiceClient;
import com.libraflow.borrowingservice.entity.Borrowing;
import com.libraflow.borrowingservice.entity.BorrowingStatus;
import com.libraflow.borrowingservice.entity.BorrowSaga;
import com.libraflow.borrowingservice.entity.IdempotencyRecord;
import com.libraflow.borrowingservice.exception.BorrowingNotFoundException;
import com.libraflow.borrowingservice.exception.BorrowSagaNotFoundException;
import com.libraflow.borrowingservice.exception.IdempotencyConflictException;
import com.libraflow.borrowingservice.exception.InvalidBorrowingStateException;
import com.libraflow.borrowingservice.messaging.event.EventPayloads;
import com.libraflow.borrowingservice.messaging.event.EventTypes;
import com.libraflow.borrowingservice.messaging.outbox.OutboxService;
import com.libraflow.borrowingservice.repository.BorrowingRepository;
import com.libraflow.borrowingservice.repository.BorrowSagaRepository;
import com.libraflow.borrowingservice.repository.IdempotencyRecordRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.UUID;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class BorrowingService {
    private final BorrowingRepository repository;
    private final BorrowSagaRepository sagas;
    private final UserServiceClient users;
    private final BookServiceClient books;
    private final OutboxService outbox;
    private final Clock clock;
    private final IdempotencyRecordRepository idempotencyRecords;

    public BorrowingService(BorrowingRepository repository, BorrowSagaRepository sagas, UserServiceClient users,
                            BookServiceClient books, OutboxService outbox, Clock clock,
                            IdempotencyRecordRepository idempotencyRecords) {
        this.repository = repository;
        this.sagas = sagas;
        this.users = users;
        this.books = books;
        this.outbox = outbox;
        this.clock = clock;
        this.idempotencyRecords = idempotencyRecords;
    }

    public BorrowRequestResponse borrow(String borrowerEmail, String bearerToken, UUID bookId) {
        return borrow(borrowerEmail, bearerToken, bookId, UUID.randomUUID().toString());
    }

    public BorrowRequestResponse borrow(String borrowerEmail, String bearerToken, UUID bookId, String idempotencyKey) {
        if (idempotencyKey == null || idempotencyKey.isBlank() || idempotencyKey.length() > 200)
            throw new IllegalArgumentException("Idempotency-Key must contain between 1 and 200 characters");
        users.verifyActiveUser(borrowerEmail, bearerToken);
        var existing = idempotencyRecords.findByBorrowerEmailAndIdempotencyKey(borrowerEmail, idempotencyKey);
        if (existing.isPresent()) {
            if (!existing.get().getBookId().equals(bookId))
                throw new IdempotencyConflictException("Idempotency-Key was already used with a different book");
            return new BorrowRequestResponse(existing.get().getRequestId(), existing.get().getBookId(), "REQUESTED",
                    null, null, existing.get().getCreatedAt(), existing.get().getCreatedAt());
        }
        Instant now = clock.instant();
        BorrowSaga saga = sagas.saveAndFlush(new BorrowSaga(bookId, borrowerEmail, now));
        idempotencyRecords.save(new IdempotencyRecord(borrowerEmail, idempotencyKey, bookId, saga.getId(), now));
        outbox.borrowRequested(saga.getId(),
                new EventPayloads.BorrowRequested(saga.getId(), bookId, borrowerEmail));
        return BorrowRequestResponse.from(saga);
    }

    @Transactional(readOnly = true)
    public BorrowRequestResponse getBorrowRequest(UUID requestId, String borrowerEmail) {
        return sagas.findByIdAndBorrowerEmail(requestId, borrowerEmail)
                .map(BorrowRequestResponse::from)
                .orElseThrow(() -> new BorrowSagaNotFoundException(requestId));
    }

    public BorrowingResponse returnBook(UUID borrowingId, String borrowerEmail) {
        Borrowing borrowing = repository.findByIdAndBorrowerEmailForUpdate(borrowingId, borrowerEmail)
                .orElseThrow(() -> new BorrowingNotFoundException(borrowingId));
        if (borrowing.getStatus() == BorrowingStatus.RETURNED) {
            throw new InvalidBorrowingStateException("Book has already been returned");
        }

        books.release(borrowing.getBookId());
        Instant returnedAt = clock.instant();
        borrowing.markReturned(returnedAt);
        try {
            Borrowing saved = repository.saveAndFlush(borrowing);
            outbox.borrowingEvent(EventTypes.BOOK_RETURNED, borrowing.getId(),
                    new EventPayloads.Returned(borrowing.getId(), borrowing.getBookId(), borrowerEmail, returnedAt.toString()));
            return BorrowingResponse.from(saved);
        } catch (RuntimeException persistenceFailure) {
            try {
                books.reserve(borrowing.getBookId());
            } catch (RuntimeException compensationFailure) {
                persistenceFailure.addSuppressed(compensationFailure);
            }
            throw persistenceFailure;
        }
    }

    @Transactional(readOnly = true)
    public Page<BorrowingResponse> history(String borrowerEmail, int page, int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException("page must be non-negative and size must be between 1 and 100");
        }
        return repository.findByBorrowerEmail(borrowerEmail,
                        PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "borrowedAt")))
                .map(BorrowingResponse::from);
    }

    @Transactional(readOnly = true)
    public Page<BorrowingResponse> allHistory(int page, int size) {
        validatePage(page, size);
        return repository.findAll(PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "borrowedAt")))
                .map(BorrowingResponse::from);
    }

    @Transactional(readOnly = true)
    public BorrowingStats stats() {
        Instant now = clock.instant();
        Instant today = now.atZone(ZoneOffset.UTC).toLocalDate().atStartOfDay().toInstant(ZoneOffset.UTC);
        Instant tomorrow = today.plusSeconds(86_400);
        Instant monthStart = YearMonth.from(now.atZone(ZoneOffset.UTC)).atDay(1).atStartOfDay().toInstant(ZoneOffset.UTC);
        long borrowed = repository.countByStatus(BorrowingStatus.BORROWED);
        long returned = repository.countByStatus(BorrowingStatus.RETURNED);
        return new BorrowingStats(borrowed + returned, borrowed, returned,
                repository.countByStatusAndDueAtBetween(BorrowingStatus.BORROWED, today, tomorrow),
                repository.countByStatusAndDueAtBefore(BorrowingStatus.BORROWED, now),
                repository.countByBorrowedAtGreaterThanEqual(monthStart));
    }

    @Transactional(readOnly = true)
    public CirculationReport report(LocalDate from, LocalDate to) {
        if (from == null || to == null || to.isBefore(from) || from.plusDays(366).isBefore(to)) {
            throw new IllegalArgumentException("Report dates must be ordered and span no more than 367 days");
        }
        Instant start = from.atStartOfDay().toInstant(ZoneOffset.UTC);
        Instant end = to.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC);
        long checkouts = repository.countByBorrowedAtGreaterThanEqualAndBorrowedAtLessThan(start, end);
        long returns = repository.countByReturnedAtGreaterThanEqualAndReturnedAtLessThan(start, end);
        List<DailyTotals> days = repository.dailyCirculation(from, to).stream()
                .map(day -> new DailyTotals(day.getDay(), day.getCheckouts(), day.getReturns())).toList();
        return new CirculationReport(from, to, checkouts, returns, checkouts - returns, days);
    }

    private static void validatePage(int page, int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException("page must be non-negative and size must be between 1 and 100");
        }
    }

    public record BorrowingStats(long totalRecords, long active, long returned, long dueToday,
                                 long overdue, long newThisMonth) { }
    public record DailyTotals(LocalDate day, long checkouts, long returns) { }
    public record CirculationReport(LocalDate from, LocalDate to, long checkouts, long returns,
                                    long netLoans, List<DailyTotals> daily) { }
}
