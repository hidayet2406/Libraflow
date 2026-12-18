package com.libraflow.borrowingservice.messaging.event;

import java.util.UUID;

public final class EventPayloads {
    private EventPayloads() { }
    public record BorrowRequested(UUID sagaId, UUID bookId, String borrowerEmail) { }
    public record ReservationResult(UUID sagaId, UUID bookId, String borrowerEmail, String reason) { }
    public record ReservationCancelled(UUID sagaId, UUID bookId, String reason) { }
    public record Borrowed(UUID sagaId, UUID borrowingId, UUID bookId, String borrowerEmail) { }
    public record Returned(UUID borrowingId, UUID bookId, String borrowerEmail, String returnedAt) { }
}
