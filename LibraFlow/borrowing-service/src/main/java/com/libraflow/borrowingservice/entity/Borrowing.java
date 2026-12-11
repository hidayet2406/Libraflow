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
@Table(name = "borrowings")
public class Borrowing {
    @Id
    private UUID id;

    @Column(name = "book_id", nullable = false)
    private UUID bookId;

    @Column(name = "borrower_email", nullable = false, length = 254)
    private String borrowerEmail;

    @Column(name = "borrowed_at", nullable = false)
    private Instant borrowedAt;

    @Column(name = "due_at", nullable = false)
    private Instant dueAt;

    @Column(name = "returned_at")
    private Instant returnedAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BorrowingStatus status;

    protected Borrowing() { }

    public Borrowing(UUID bookId, String borrowerEmail, Instant borrowedAt, Instant dueAt) {
        this.id = UUID.randomUUID();
        this.bookId = bookId;
        this.borrowerEmail = borrowerEmail;
        this.borrowedAt = borrowedAt;
        this.dueAt = dueAt;
        this.status = BorrowingStatus.BORROWED;
    }

    public void markReturned(Instant returnedAt) {
        this.status = BorrowingStatus.RETURNED;
        this.returnedAt = returnedAt;
    }

    public UUID getId() { return id; }
    public UUID getBookId() { return bookId; }
    public String getBorrowerEmail() { return borrowerEmail; }
    public Instant getBorrowedAt() { return borrowedAt; }
    public Instant getDueAt() { return dueAt; }
    public Instant getReturnedAt() { return returnedAt; }
    public BorrowingStatus getStatus() { return status; }
}
