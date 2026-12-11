package com.libraflow.borrowingservice.service;

import com.libraflow.borrowingservice.client.BookServiceClient;
import com.libraflow.borrowingservice.dto.ReservationDtos.CreateReservationRequest;
import com.libraflow.borrowingservice.dto.ReservationDtos.ReservationResponse;
import com.libraflow.borrowingservice.entity.Reservation;
import com.libraflow.borrowingservice.entity.ReservationStatus;
import com.libraflow.borrowingservice.exception.BookUnavailableException;
import com.libraflow.borrowingservice.exception.ReservationNotFoundException;
import com.libraflow.borrowingservice.repository.ReservationRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReservationService {
    private final ReservationRepository reservations;
    private final BookServiceClient books;
    private final Clock clock;

    public ReservationService(ReservationRepository reservations, BookServiceClient books, Clock clock) {
        this.reservations = reservations;
        this.books = books;
        this.clock = clock;
    }

    @Transactional
    public ReservationResponse create(String email, CreateReservationRequest request) {
        books.verifyExists(request.bookId());
        Instant now = clock.instant();
        Reservation reservation = new Reservation(request.bookId(), email, request.pickupBranch().strip(), now);
        try {
            books.reserve(request.bookId());
            reservation.markReady(now.plusSeconds(7 * 86_400L));
        } catch (BookUnavailableException ignored) {
            // An unavailable title stays in the hold queue without changing its inventory.
        }
        reservation = reservations.save(reservation);
        return ReservationResponse.from(reservation);
    }

    @Transactional(readOnly = true)
    public Page<ReservationResponse> mine(String email, int page, int size) {
        validatePage(page, size);
        return reservations.findByBorrowerEmail(email, PageRequest.of(page, size,
                Sort.by(Sort.Direction.DESC, "requestedAt"))).map(ReservationResponse::from);
    }

    @Transactional(readOnly = true)
    public Page<ReservationResponse> all(int page, int size) {
        validatePage(page, size);
        return reservations.findAll(PageRequest.of(page, size,
                Sort.by(Sort.Direction.DESC, "requestedAt"))).map(ReservationResponse::from);
    }

    @Transactional
    public ReservationResponse cancel(String email, UUID id) {
        Reservation reservation = reservations.findByIdAndBorrowerEmail(id, email)
                .orElseThrow(() -> new ReservationNotFoundException(id));
        if (reservation.getStatus() == ReservationStatus.CANCELLED) {
            throw new IllegalArgumentException("Only open reservations can be cancelled");
        }
        if (reservation.getStatus() == ReservationStatus.READY_FOR_PICKUP) books.release(reservation.getBookId());
        reservation.updateStatus(ReservationStatus.CANCELLED, null);
        return ReservationResponse.from(reservation);
    }

    @Transactional
    public ReservationResponse updateStatus(UUID id, ReservationStatus status) {
        Reservation reservation = reservations.findById(id).orElseThrow(() -> new ReservationNotFoundException(id));
        if (status == ReservationStatus.FULFILLED) {
            throw new IllegalArgumentException("Reservations are completed through the borrowing workflow");
        }
        if (reservation.getStatus() == ReservationStatus.CANCELLED) {
            throw new IllegalArgumentException("Closed reservations cannot be changed");
        }
        if (status == ReservationStatus.READY_FOR_PICKUP && reservation.getStatus() != ReservationStatus.READY_FOR_PICKUP) {
            books.reserve(reservation.getBookId());
        } else if (reservation.getStatus() == ReservationStatus.READY_FOR_PICKUP && status != ReservationStatus.READY_FOR_PICKUP) {
            books.release(reservation.getBookId());
        }
        Instant pickupBy = status == ReservationStatus.READY_FOR_PICKUP ? clock.instant().plusSeconds(7 * 86_400L) : null;
        reservation.updateStatus(status, pickupBy);
        return ReservationResponse.from(reservation);
    }

    private static void validatePage(int page, int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException("page must be non-negative and size must be between 1 and 100");
        }
    }
}
