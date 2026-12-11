package com.libraflow.notificationservice.dto;

import com.libraflow.notificationservice.entity.NotificationRecord;
import java.time.Instant;
import java.util.UUID;

public record NotificationResponse(UUID id, String eventType, String recipient, String status,
                                   Instant createdAt, UUID bookId, UUID borrowingId,
                                   Instant readAt, boolean unread) {
    public static NotificationResponse from(NotificationRecord record) {
        return new NotificationResponse(record.getEventId(), record.getEventType(), record.getRecipient(),
                record.getStatus(), record.getCreatedAt(), record.getBookId(), record.getBorrowingId(),
                record.getReadAt(), record.getReadAt() == null);
    }
}
