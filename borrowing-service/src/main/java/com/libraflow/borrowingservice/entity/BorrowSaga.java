package com.libraflow.borrowingservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Enumerated;
import jakarta.persistence.EnumType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "borrow_sagas")
public class BorrowSaga {
    @Id
    private UUID id;
    @Column(name = "book_id", nullable = false)
    private UUID bookId;
    @Column(name = "borrower_email", nullable = false, length = 254)
    private String borrowerEmail;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private BorrowSagaStatus status;
    @Column(name = "borrowing_id")
    private UUID borrowingId;
    @Column(name = "failure_reason", length = 500)
    private String failureReason;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected BorrowSaga() { }

    public BorrowSaga(UUID bookId, String borrowerEmail, Instant now) {
        this.id = UUID.randomUUID();
        this.bookId = bookId;
        this.borrowerEmail = borrowerEmail;
        this.status = BorrowSagaStatus.REQUESTED;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public void borrowed(UUID borrowingId, Instant now) {
        this.status = BorrowSagaStatus.BORROWED;
        this.borrowingId = borrowingId;
        this.failureReason = null;
        this.updatedAt = now;
    }

    public void reject(String reason, Instant now) {
        this.status = BorrowSagaStatus.REJECTED;
        this.failureReason = reason;
        this.updatedAt = now;
    }

    public void requestCancellation(String reason, Instant now) {
        this.status = BorrowSagaStatus.CANCELLATION_REQUESTED;
        this.failureReason = reason;
        this.updatedAt = now;
    }

    public void cancel(Instant now) {
        this.status = BorrowSagaStatus.CANCELLED;
        this.updatedAt = now;
    }

    public UUID getId() { return id; }
    public UUID getBookId() { return bookId; }
    public String getBorrowerEmail() { return borrowerEmail; }
    public BorrowSagaStatus getStatus() { return status; }
    public UUID getBorrowingId() { return borrowingId; }
    public String getFailureReason() { return failureReason; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
