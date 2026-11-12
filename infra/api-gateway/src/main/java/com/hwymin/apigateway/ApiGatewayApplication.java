package com.hwymin.apigateway;

import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.timelimiter.TimeLimiterConfig;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.circuitbreaker.resilience4j.ReactiveResilience4JCircuitBreakerFactory;
import org.springframework.cloud.circuitbreaker.resilience4j.Resilience4JConfigBuilder;
import org.springframework.cloud.client.circuitbreaker.Customizer;
import org.springframework.cloud.gateway.filter.ratelimit.KeyResolver;
import org.springframework.cloud.gateway.filter.ratelimit.RedisRateLimiter;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.GatewayFilterSpec;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.cloud.gateway.route.builder.UriSpec;
import org.springframework.cloud.gateway.support.RouteMetadataUtils;
import org.springframework.context.annotation.Bean;
import org.springframework.util.unit.DataSize;
import reactor.core.publisher.Mono;

import java.time.Duration;

@SpringBootApplication
public class ApiGatewayApplication {

	private static final DataSize JSON_LIMIT = DataSize.ofMegabytes(1);
	private static final DataSize UPLOAD_LIMIT = DataSize.ofMegabytes(11);
	private static final String UPLOAD_BREAKER = "upload-cb";
	private static final int UPLOAD_TIMEOUT_MS = 30_000;
	private static final int NO_TIMEOUT = -1;

	public static void main(String[] args) {
		SpringApplication.run(ApiGatewayApplication.class, args);
	}

	@Bean
	public RouteLocator routeConfig(RouteLocatorBuilder builder, ServiceUris service) {
		return builder.routes()
				.route("auth", r -> r.path("/api/v1/auth/**")
						.filters(f -> guarded(f, "user-service-cb", JSON_LIMIT, "forward:/fallback"))
						.uri(service.uri("user-service")))
				.route("avatar", r -> r.path("/api/v1/users/me/avatar")
						.filters(f -> guarded(f, UPLOAD_BREAKER, UPLOAD_LIMIT, "forward:/fallback")
								.metadata(RouteMetadataUtils.RESPONSE_TIMEOUT_ATTR, UPLOAD_TIMEOUT_MS))
						.uri(service.uri("user-service")))
				.route("user-service", r -> r.path("/api/v1/users/**")
						.filters(f -> guarded(f, "user-service-cb", JSON_LIMIT, "forward:/fallback"))
						.uri(service.uri("user-service")))
				.route("comment-service", r -> r.path("/api/v1/comments/**", "/api/v1/posts/*/comments",
						"/api/v1/posts/*/comments/**")
						.filters(f -> guarded(f, "comment-service-cb", JSON_LIMIT, "forward:/fallback"))
						.uri(service.uri("comment-service")))
				.route("media", r -> r.path("/api/v1/media/**")
						.filters(f -> guarded(f, UPLOAD_BREAKER, UPLOAD_LIMIT, "forward:/fallback")
								.metadata(RouteMetadataUtils.RESPONSE_TIMEOUT_ATTR, UPLOAD_TIMEOUT_MS))
						.uri(service.uri("post-service")))
				.route("post-service", r -> r.path("/api/v1/posts/**", "/api/v1/stories/**")
						.filters(f -> guarded(f, "post-service-cb", JSON_LIMIT, "forward:/fallback"))
						.uri(service.uri("post-service")))
				.route("friend-service", r -> r.path("/api/v1/friends/**", "/api/v1/blocks/**")
						.filters(f -> guarded(f, "friend-service-cb", JSON_LIMIT, "forward:/fallback"))
						.uri(service.uri("friend-service")))
				.route("feed-service", r -> r.path("/api/v1/feed/**")
						.filters(f -> guarded(f, "feed-service-cb", JSON_LIMIT, "forward:/fallback/feed"))
						.uri(service.uri("feed-service")))
				.route("feed-fallback", r -> r.path("/fallback/feed")
						.filters(f -> f.setPath("/api/v1/posts/feed")
								.circuitBreaker(c -> c.setName("post-service-cb").setFallbackUri("forward:/fallback")))
						.uri(service.uri("post-service")))
				.route("notification-stream", r -> r.path("/api/v1/notifications/stream")
						.metadata(RouteMetadataUtils.RESPONSE_TIMEOUT_ATTR, NO_TIMEOUT)
						.uri(service.uri("notification-service")))
				.route("notification-service", r -> r.path("/api/v1/notifications/**")
						.filters(f -> guarded(f, "notification-service-cb", JSON_LIMIT, "forward:/fallback"))
						.uri(service.uri("notification-service")))
				.route("interaction-service", r -> r.path("/api/v1/reactions/**")
						.filters(f -> guarded(f, "interaction-service-cb", JSON_LIMIT, "forward:/fallback"))
						.uri(service.uri("interaction-service")))
				.build();
	}

	private static UriSpec guarded(GatewayFilterSpec filter, String breaker, DataSize limit, String fallback) {
		return filter.setRequestSize(limit).circuitBreaker(c -> c.setName(breaker).setFallbackUri(fallback));
	}

	@Bean
	public Customizer<ReactiveResilience4JCircuitBreakerFactory> defaultCustomizer() {
		return factory -> {
			factory.configureDefault(id -> new Resilience4JConfigBuilder(id)
					.circuitBreakerConfig(CircuitBreakerConfig.ofDefaults())
					.timeLimiterConfig(TimeLimiterConfig.custom().timeoutDuration(Duration.ofSeconds(6)).build()).build());
			factory.configure(b -> b.circuitBreakerConfig(CircuitBreakerConfig.ofDefaults())
					.timeLimiterConfig(TimeLimiterConfig.custom().timeoutDuration(Duration.ofSeconds(35)).build()).build(),
					UPLOAD_BREAKER);
		};
	}

	@Bean
	public RedisRateLimiter redisRateLimiter() {
		return new RedisRateLimiter(2, 5, 1);
	}

	@Bean
	KeyResolver userKeyResolver() {
		return exchange -> Mono.justOrEmpty(exchange.getRequest().getQueryParams().getFirst("user"))
				.defaultIfEmpty("anonymous");
	}
}
