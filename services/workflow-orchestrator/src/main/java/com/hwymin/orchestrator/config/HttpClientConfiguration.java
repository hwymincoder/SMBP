package com.hwymin.orchestrator.config;

import com.hwymin.orchestrator.infrastructure.client.FeedServiceClient;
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

	private static RestClient restClient(RestClient.Builder builder, URI baseUrl, BackfillProperties properties) {
		HttpClient http = HttpClients.custom()
				// KHÔNG retry ở tầng HTTP. Mặc định Apache HttpClient tự thử lại (kể cả với 503 có Retry-After), và
				// retry ẩn đó cộng với retry của job Zeebe sẽ nhân số lần gọi thật lên mà không ai thấy. Retry là việc
				// của Zeebe, một tầng duy nhất; lỗi tạm thời thì để nó nổi lên thành TransientFailure.
				.disableAutomaticRetries()
				.setConnectionManager(PoolingHttpClientConnectionManagerBuilder.create()
						.setDefaultConnectionConfig(ConnectionConfig.custom()
								.setConnectTimeout(Timeout.of(properties.connectTimeout())).build())
						.build())
				.setDefaultRequestConfig(RequestConfig.custom()
						.setResponseTimeout(Timeout.of(properties.responseTimeout())).build())
				.build();
		return builder.baseUrl(baseUrl.toString()).requestFactory(new HttpComponentsClientHttpRequestFactory(http))
				.build();
	}
}
