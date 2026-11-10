package com.hwymin.messaging.event;

import tools.jackson.databind.JsonNode;

import java.time.Instant;
import java.util.UUID;

public record EventEnvelope(UUID eventId, String eventType, String aggregateId, Instant occurredAt, JsonNode payload) {
}
