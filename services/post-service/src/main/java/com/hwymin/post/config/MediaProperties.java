package com.hwymin.post.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("media")
public record MediaProperties(String endpoint, String accessKey, String secretKey, String bucket, String publicUrl) {
}
