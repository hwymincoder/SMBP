package com.hwymin.orchestrator.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.net.URI;
import java.time.Duration;

@ConfigurationProperties("backfill")
public record BackfillProperties(
		URI postServiceUrl,
		URI feedServiceUrl,
		URI interactionServiceUrl,
		URI commentServiceUrl,
		URI friendServiceUrl,
		@DefaultValue("30") int sinceDays,
		@DefaultValue("50") int candidateLimit,
		@DefaultValue("90") int affinityDays,
		@DefaultValue("PT2S") Duration connectTimeout,
		@DefaultValue("PT5S") Duration responseTimeout,
		@DefaultValue("PT0.5S") Duration retryBackoff) {
}
