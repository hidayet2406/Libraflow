package com.libraflow.bookservice.messaging.event;

import java.util.UUID;

public final class BorrowingEvents {
    private BorrowingEvents() { }
    public record BorrowRequested(UUID sagaId, UUID bookId, String borrowerEmail) { }
    public record ReservationCancelled(UUID sagaId, UUID bookId, String reason) { }
    public record ReservationResult(UUID sagaId, UUID bookId, String borrowerEmail, String reason) { }
}
