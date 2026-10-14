package com.hwymin.core.config.http;

import com.hwymin.core.config.properties.HttpClientProperties;
import com.sun.net.httpserver.HttpServer;
import org.apache.hc.client5.http.classic.methods.HttpGet;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class HttpClientConfigTest {

	@Test
	void defaultClientDoesNotRetryAServiceUnavailableResponse() throws Exception {
		AtomicInteger attempts = new AtomicInteger();
		HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
		server.createContext("/retry", exchange -> {
			int attempt = attempts.incrementAndGet();
			if (attempt == 1) {
				exchange.getResponseHeaders().add("Retry-After", "0");
			}
			exchange.sendResponseHeaders(attempt == 1 ? 503 : 200, -1);
			exchange.close();
		});
		server.start();
		try {
			HttpClientProperties properties = new HttpClientProperties();
			properties.setResponseTimeout(Duration.ofSeconds(2));
			HttpClientConfig config = new HttpClientConfig(properties);
			try (CloseableHttpClient client = config.httpClient(config.poolingHttpClientConnectionManager(),
					config.connectionKeepAliveStrategy())) {
				int status = client.execute(new HttpGet("http://127.0.0.1:" + server.getAddress().getPort() + "/retry"),
						response -> response.getCode());
				assertThat(status).isEqualTo(503);
				assertThat(attempts).hasValue(1);
			}
		} finally {
			server.stop(0);
		}
	}
}
