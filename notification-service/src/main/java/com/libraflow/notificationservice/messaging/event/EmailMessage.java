package com.libraflow.notificationservice.messaging.event;

import java.util.UUID;

public record EmailMessage(UUID eventId, String recipient, String subject, String body,
                           String eventType, UUID bookId, UUID borrowingId) { }
