package com.libraflow.borrowingservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "idempotency_records")
public class IdempotencyRecord {
    @Id
    private UUID id;
    @Column(name = "borrower_email", nullable = false, length = 254)
    private String borrowerEmail;
    @Column(name = "idempotency_key", nullable = false, length = 200)
    private String idempotencyKey;
    @Column(name = "book_id", nullable = false)
    private UUID bookId;
    @Column(name = "request_id", nullable = false)
    private UUID requestId;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected IdempotencyRecord() { }
    public IdempotencyRecord(String borrowerEmail, String idempotencyKey, UUID bookId, UUID requestId, Instant createdAt) {
        this.id = UUID.randomUUID(); this.borrowerEmail = borrowerEmail; this.idempotencyKey = idempotencyKey;
        this.bookId = bookId; this.requestId = requestId; this.createdAt = createdAt;
    }
    public UUID getBookId() { return bookId; }
    public UUID getRequestId() { return requestId; }
    public Instant getCreatedAt() { return createdAt; }
}
