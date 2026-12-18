package com.libraflow.notificationservice.messaging.event;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.util.UUID;

public record EventEnvelope(UUID eventId, String eventType, Instant timestamp, UUID correlationId, JsonNode payload) { }
