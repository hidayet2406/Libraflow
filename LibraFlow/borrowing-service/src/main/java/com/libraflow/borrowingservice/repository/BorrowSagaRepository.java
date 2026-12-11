package com.libraflow.borrowingservice.repository;

import com.libraflow.borrowingservice.entity.BorrowSaga;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BorrowSagaRepository extends JpaRepository<BorrowSaga, UUID> {
    Optional<BorrowSaga> findByIdAndBorrowerEmail(UUID id, String borrowerEmail);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from BorrowSaga s where s.id = :id")
    Optional<BorrowSaga> findByIdForUpdate(@Param("id") UUID id);
}
