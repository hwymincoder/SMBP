package com.hwymin.orchestrator.config;

import com.hwymin.orchestrator.infrastructure.client.CommentServiceClient;
import com.hwymin.orchestrator.infrastructure.client.FeedServiceClient;
import com.hwymin.orchestrator.infrastructure.client.FriendServiceClient;
import com.hwymin.orchestrator.infrastructure.client.InteractionServiceClient;
import com.hwymin.orchestrator.infrastructure.client.PostServiceClient;
import org.apache.hc.client5.http.classic.HttpClient;
import org.apache.hc.client5.http.config.ConnectionConfig;
import org.apache.hc.client5.http.config.RequestConfig;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManagerBuilder;
import org.apache.hc.core5.util.Timeout;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.URI;

@Configuration(proxyBeanMethods = false)
class HttpClientConfiguration {

	@Bean
	PostServiceClient postServiceClient(RestClient.Builder builder, BackfillProperties properties) {
		return new PostServiceClient(restClient(builder, properties.postServiceUrl(), properties));
	}

	@Bean
	FeedServiceClient feedServiceClient(RestClient.Builder builder, BackfillProperties properties) {
		return new FeedServiceClient(restClient(builder, properties.feedServiceUrl(), properties));
	}

	@Bean
	InteractionServiceClient interactionServiceClient(RestClient.Builder builder, BackfillProperties properties) {
		return new InteractionServiceClient(restClient(builder, properties.interactionServiceUrl(), properties));
	}

	@Bean
	CommentServiceClient commentServiceClient(RestClient.Builder builder, BackfillProperties properties) {
		return new CommentServiceClient(restClient(builder, properties.commentServiceUrl(), properties));
	}

	@Bean
	FriendServiceClient friendServiceClient(RestClient.Builder builder, BackfillProperties properties) {
		return new FriendServiceClient(restClient(builder, properties.friendServiceUrl(), properties));
	}

	private static RestClient restClient(RestClient.Builder builder, URI baseUrl, BackfillProperties properties) {
		HttpClient http = HttpClients.custom()
				.disableAutomaticRetries()
				.setConnectionManager(PoolingHttpClientConnectionManagerBuilder.create()
						.setDefaultConnectionConfig(ConnectionConfig.custom()
								.setConnectTimeout(Timeout.of(properties.connectTimeout())).build())
						.build())
				.setDefaultRequestConfig(RequestConfig.custom()
						.setResponseTimeout(Timeout.of(properties.responseTimeout())).build())
				.build();
		return builder.clone().baseUrl(baseUrl.toString())
				.requestFactory(new HttpComponentsClientHttpRequestFactory(http)).build();
	}
}
