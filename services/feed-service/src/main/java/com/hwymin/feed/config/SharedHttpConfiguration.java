package com.hwymin.feed.config;

import com.hwymin.core.config.WebConfig;
import com.hwymin.core.config.http.HttpClientConfig;
import com.hwymin.core.config.properties.HttpClientProperties;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/** Only the MVC conversion and pooled outbound HTTP pieces of hwymin-core are enabled here. */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(HttpClientProperties.class)
@Import({WebConfig.class, HttpClientConfig.class})
public class SharedHttpConfiguration {

	@Bean("feedRestClient")
	RestClient feedRestClient(RestClient.Builder builder, CloseableHttpClient httpClient) {
		return builder.requestFactory(new HttpComponentsClientHttpRequestFactory(httpClient)).build();
	}
}
