package com.hwymin.orchestrator.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

/**
 * Tuning of the friend-backfill saga. The {@code backfill.*-service-url} properties are read directly by the
 * {@code @FeignClient}s in {@code infrastructure.client}, and their HTTP timeouts live under
 * {@code spring.cloud.openfeign.client.config.default}.
 */
@ConfigurationProperties("backfill")
public record BackfillProperties(
		@DefaultValue("30") int sinceDays,
		@DefaultValue("50") int candidateLimit,
		@DefaultValue("90") int affinityDays,
		@DefaultValue("PT0.5S") Duration retryBackoff) {
}
