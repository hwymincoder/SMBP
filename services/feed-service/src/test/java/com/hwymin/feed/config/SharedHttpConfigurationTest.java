package com.hwymin.feed.config;

import com.hwymin.core.config.CoreConfig;
import com.hwymin.core.handler.GlobalExceptionHandler;
import com.sun.net.httpserver.HttpServer;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

import java.net.InetSocketAddress;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class SharedHttpConfigurationTest {

	private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
			.withUserConfiguration(SharedHttpConfiguration.class, RestClientBuilderForTest.class)
			.withPropertyValues("http.client.automatic-retries-enabled=false");

	@Test
	void feedUsesTheSharedClientWithoutLoadingUnrelatedCoreConfiguration() throws Exception {
		AtomicInteger attempts = new AtomicInteger();
		HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
		server.createContext("/post", exchange -> {
			int attempt = attempts.incrementAndGet();
			if (attempt == 1) {
				exchange.getResponseHeaders().add("Retry-After", "0");
			}
			exchange.sendResponseHeaders(attempt == 1 ? 503 : 200, -1);
			exchange.close();
		});
		server.start();
		try {
			contextRunner.run(context -> {
				assertThat(context).hasSingleBean(CloseableHttpClient.class);
				assertThat(context).doesNotHaveBean(CoreConfig.class);
				assertThat(context).doesNotHaveBean(GlobalExceptionHandler.class);
				RestClient client = context.getBean("feedRestClient", RestClient.class);
				int status = client.get()
						.uri("http://127.0.0.1:" + server.getAddress().getPort() + "/post")
						.exchange((request, response) -> response.getStatusCode().value());
				assertThat(status).isEqualTo(503);
				assertThat(attempts).hasValue(1);
			});
		} finally {
			server.stop(0);
		}
	}

	@Configuration(proxyBeanMethods = false)
	static class RestClientBuilderForTest {
		@Bean
		RestClient.Builder restClientBuilder() {
			return RestClient.builder();
		}
	}
}
