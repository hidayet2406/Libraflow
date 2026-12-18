package com.libraflow.borrowingservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "reservations")
public class Reservation {
    @Id
    private UUID id;

    @Column(name = "book_id", nullable = false)
    private UUID bookId;

    @Column(name = "borrower_email", nullable = false, length = 254)
    private String borrowerEmail;

    @Column(name = "pickup_branch", nullable = false, length = 120)
    private String pickupBranch;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private ReservationStatus status;

    @Column(name = "requested_at", nullable = false)
    private Instant requestedAt;

    @Column(name = "pickup_by")
    private Instant pickupBy;

    protected Reservation() { }

    public Reservation(UUID bookId, String borrowerEmail, String pickupBranch, Instant requestedAt) {
        this.id = UUID.randomUUID();
        this.bookId = bookId;
        this.borrowerEmail = borrowerEmail;
        this.pickupBranch = pickupBranch;
        this.requestedAt = requestedAt;
        this.status = ReservationStatus.QUEUED;
    }

    public void updateStatus(ReservationStatus status, Instant pickupBy) {
        this.status = status;
        this.pickupBy = pickupBy;
    }

    public void markReady(Instant pickupBy) {
        this.status = ReservationStatus.READY_FOR_PICKUP;
        this.pickupBy = pickupBy;
    }

    public UUID getId() { return id; }
    public UUID getBookId() { return bookId; }
    public String getBorrowerEmail() { return borrowerEmail; }
    public String getPickupBranch() { return pickupBranch; }
    public ReservationStatus getStatus() { return status; }
    public Instant getRequestedAt() { return requestedAt; }
    public Instant getPickupBy() { return pickupBy; }
}
