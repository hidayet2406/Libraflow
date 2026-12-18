package com.libraflow.borrowingservice.dto;

import com.libraflow.borrowingservice.entity.Reservation;
import com.libraflow.borrowingservice.entity.ReservationStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

public final class ReservationDtos {
    private ReservationDtos() { }

    public record CreateReservationRequest(@NotNull UUID bookId,
                                           @NotBlank @Size(max = 120) String pickupBranch) { }
    public record UpdateReservationStatusRequest(@NotNull ReservationStatus status) { }
    public record ReservationResponse(UUID id, UUID bookId, String borrowerEmail, String pickupBranch,
                                      ReservationStatus status, Instant requestedAt, Instant pickupBy) {
        public static ReservationResponse from(Reservation reservation) {
            return new ReservationResponse(reservation.getId(), reservation.getBookId(),
                    reservation.getBorrowerEmail(), reservation.getPickupBranch(), reservation.getStatus(),
                    reservation.getRequestedAt(), reservation.getPickupBy());
        }
    }
}
