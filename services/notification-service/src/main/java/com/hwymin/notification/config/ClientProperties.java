package com.hwymin.notification.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.net.URI;

@ConfigurationProperties("clients")
public record ClientProperties(URI friendServiceUrl, URI userServiceUrl) {
}
