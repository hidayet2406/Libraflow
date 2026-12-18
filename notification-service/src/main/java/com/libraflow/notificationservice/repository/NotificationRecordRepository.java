package com.libraflow.notificationservice.repository;

import com.libraflow.notificationservice.entity.NotificationRecord;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

public interface NotificationRecordRepository extends JpaRepository<NotificationRecord, UUID> {
    Page<NotificationRecord> findByRecipient(String recipient, Pageable pageable);
    Page<NotificationRecord> findByRecipientAndReadAtIsNull(String recipient, Pageable pageable);
    long countByRecipientAndReadAtIsNull(String recipient);

    @Modifying
    @Transactional
    @Query("update NotificationRecord n set n.readAt = CURRENT_TIMESTAMP where n.eventId = :id and n.recipient = :recipient and n.readAt is null")
    int markRead(@Param("id") UUID id, @Param("recipient") String recipient);

    @Modifying
    @Transactional
    @Query("update NotificationRecord n set n.readAt = CURRENT_TIMESTAMP where n.recipient = :recipient and n.readAt is null")
    int markAllRead(@Param("recipient") String recipient);
}
