package com.libraflow.borrowingservice.dto;

import com.libraflow.borrowingservice.entity.Borrowing;
import com.libraflow.borrowingservice.entity.BorrowingStatus;
import com.libraflow.borrowingservice.entity.BorrowSaga;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.UUID;

public final class BorrowingDtos {
    private BorrowingDtos() { }

    public record BorrowRequest(@NotNull UUID bookId) { }

    public record BorrowRequestResponse(UUID requestId, UUID bookId, String status, UUID borrowingId,
                                       String failureReason, Instant createdAt, Instant updatedAt) {
        public static BorrowRequestResponse from(BorrowSaga saga) {
            return new BorrowRequestResponse(saga.getId(), saga.getBookId(), saga.getStatus().name(),
                    saga.getBorrowingId(), saga.getFailureReason(), saga.getCreatedAt(), saga.getUpdatedAt());
        }
    }

    public record BorrowingResponse(UUID id, UUID bookId, String borrowerEmail, Instant borrowedAt,
                                    Instant dueAt, Instant returnedAt, BorrowingStatus status) {
        public static BorrowingResponse from(Borrowing borrowing) {
            return new BorrowingResponse(borrowing.getId(), borrowing.getBookId(), borrowing.getBorrowerEmail(),
                    borrowing.getBorrowedAt(), borrowing.getDueAt(), borrowing.getReturnedAt(), borrowing.getStatus());
        }
    }
}
