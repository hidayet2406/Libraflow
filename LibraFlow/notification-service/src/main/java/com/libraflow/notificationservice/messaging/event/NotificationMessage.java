package com.libraflow.notificationservice.messaging.event;

import java.time.Instant;
import java.util.UUID;

public record NotificationMessage(UUID eventId, String eventType, Instant timestamp, UUID correlationId,
                                  String recipient, UUID bookId, UUID borrowingId) { }
