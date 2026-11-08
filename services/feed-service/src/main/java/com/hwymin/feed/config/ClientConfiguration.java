package com.hwymin.feed.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;

@Configuration(proxyBeanMethods = false)
class ClientConfiguration {

	@Bean
	RestClient postRestClient(RestClient.Builder builder, ClientProperties properties) {
		return client(builder, properties.postServiceUrl());
	}

	@Bean
	RestClient userRestClient(RestClient.Builder builder, ClientProperties properties) {
		return client(builder, properties.userServiceUrl());
	}

	@Bean
	RestClient interactionRestClient(RestClient.Builder builder, ClientProperties properties) {
		return client(builder, properties.interactionServiceUrl());
	}

	@Bean
	RestClient commentRestClient(RestClient.Builder builder, ClientProperties properties) {
		return client(builder, properties.commentServiceUrl());
	}

	private static RestClient client(RestClient.Builder builder, URI baseUrl) {
		JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(
				HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(1)).build());
		factory.setReadTimeout(Duration.ofSeconds(2));
		return builder.clone().baseUrl(baseUrl.toString()).requestFactory(factory).build();
	}
}
