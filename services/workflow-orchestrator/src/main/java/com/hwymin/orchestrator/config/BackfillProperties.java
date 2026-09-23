package com.hwymin.orchestrator.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.net.URI;
import java.time.Duration;

@ConfigurationProperties("backfill")
public record BackfillProperties(
		URI postServiceUrl,
		URI feedServiceUrl,
		@DefaultValue("20") int fetchLimit,
		@DefaultValue("PT2S") Duration connectTimeout,
		@DefaultValue("PT5S") Duration responseTimeout,
		/* Chờ bao lâu giữa hai lần Zeebe giao lại job sau lỗi tạm thời. Zeebe giữ job, không phải service. */
		@DefaultValue("PT0.5S") Duration retryBackoff) {
}
