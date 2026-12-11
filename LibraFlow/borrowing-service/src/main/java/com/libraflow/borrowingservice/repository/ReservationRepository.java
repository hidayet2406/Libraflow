package com.libraflow.borrowingservice.repository;

import com.libraflow.borrowingservice.entity.Reservation;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReservationRepository extends JpaRepository<Reservation, UUID> {
    Page<Reservation> findByBorrowerEmail(String borrowerEmail, Pageable pageable);
    Optional<Reservation> findByIdAndBorrowerEmail(UUID id, String borrowerEmail);
}
