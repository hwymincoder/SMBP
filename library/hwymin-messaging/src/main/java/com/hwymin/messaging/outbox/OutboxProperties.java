package com.hwymin.messaging.outbox;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

@ConfigurationProperties("hwymin.outbox")
public record OutboxProperties(
		@DefaultValue("50") int batchSize,
		@DefaultValue("PT0.5S") Duration pollInterval,
		@DefaultValue("PT10S") Duration sendTimeout) {
}
