package com.libraflow.notificationservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "notification_delivery")
public class NotificationRecord {
    @Id
    @Column(name = "event_id", nullable = false)
    private UUID eventId;
    @Column(name = "event_type", nullable = false, length = 40)
    private String eventType;
    @Column(nullable = false, length = 254)
    private String recipient;
    @Column(nullable = false, length = 20)
    private String status;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
    @Column(name = "book_id")
    private UUID bookId;
    @Column(name = "borrowing_id")
    private UUID borrowingId;
    @Column(name = "read_at")
    private Instant readAt;

    protected NotificationRecord() { }
    public NotificationRecord(UUID eventId, String eventType, String recipient, Instant createdAt) {
        this(eventId, eventType, recipient, null, null, createdAt);
    }
    public NotificationRecord(UUID eventId, String eventType, String recipient, UUID bookId,
                              UUID borrowingId, Instant createdAt) {
        this.eventId = eventId;
        this.eventType = eventType;
        this.recipient = recipient;
        this.bookId = bookId;
        this.borrowingId = borrowingId;
        this.createdAt = createdAt;
        this.status = "PENDING";
    }
    public void markQueued() { this.status = "QUEUED"; }
    public void markRead(Instant at) { if (this.readAt == null) this.readAt = at; }
    public UUID getEventId() { return eventId; }
    public String getEventType() { return eventType; }
    public String getRecipient() { return recipient; }
    public String getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public UUID getBookId() { return bookId; }
    public UUID getBorrowingId() { return borrowingId; }
    public Instant getReadAt() { return readAt; }
}
