package com.hwymin.feed.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.net.URI;

@ConfigurationProperties("clients")
public record ClientProperties(URI postServiceUrl, URI userServiceUrl, URI interactionServiceUrl, URI commentServiceUrl) {
}
