package com.libraflow.borrowingservice.repository;

import com.libraflow.borrowingservice.entity.Borrowing;
import com.libraflow.borrowingservice.entity.BorrowingStatus;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BorrowingRepository extends JpaRepository<Borrowing, UUID> {
    Page<Borrowing> findByBorrowerEmail(String borrowerEmail, Pageable pageable);

    long countByStatus(BorrowingStatus status);
    long countByStatusAndDueAtBetween(BorrowingStatus status, Instant from, Instant to);
    long countByStatusAndDueAtBefore(BorrowingStatus status, Instant before);
    long countByBorrowedAtGreaterThanEqual(Instant from);
    long countByBorrowedAtGreaterThanEqualAndBorrowedAtLessThan(Instant from, Instant to);
    long countByReturnedAtGreaterThanEqualAndReturnedAtLessThan(Instant from, Instant to);

    @Query(value = """
            select d.day::date as day,
              (select count(*) from borrowings b where b.borrowed_at >= d.day and b.borrowed_at < d.day + interval '1 day') as checkouts,
              (select count(*) from borrowings b where b.returned_at >= d.day and b.returned_at < d.day + interval '1 day') as returns
            from generate_series(cast(:from as date), cast(:to as date), interval '1 day') as d(day)
            order by d.day
            """, nativeQuery = true)
    List<DailyCirculation> dailyCirculation(@Param("from") LocalDate from, @Param("to") LocalDate to);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Borrowing b where b.id = :id and b.borrowerEmail = :email")
    Optional<Borrowing> findByIdAndBorrowerEmailForUpdate(@Param("id") UUID id, @Param("email") String email);

    interface DailyCirculation {
        LocalDate getDay();
        long getCheckouts();
        long getReturns();
    }
}
