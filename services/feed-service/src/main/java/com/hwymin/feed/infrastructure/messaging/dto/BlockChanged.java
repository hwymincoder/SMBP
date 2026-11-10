package com.hwymin.feed.infrastructure.messaging.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
public record BlockChanged(UUID blockerId, UUID blockedId) {
}
