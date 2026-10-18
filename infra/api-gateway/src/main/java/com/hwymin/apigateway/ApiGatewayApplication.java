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
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import reactor.core.publisher.Mono;

import java.time.Duration;

@SpringBootApplication
public class ApiGatewayApplication {

	public static void main(String[] args) {
		SpringApplication.run(ApiGatewayApplication.class, args);
	}

	/**
	 * Một route cho mỗi service, qua Eureka (uri "lb://<spring.application.name>", KHÔNG phải host:port cứng).
	 * Quy ước path: số nhiều của tên service, ví dụ post-service -> /posts/**. Không strip/rewrite path: request
	 * chuyển nguyên vẹn xuống service, nên path của route ở đây phải khớp @RequestMapping gốc của controller
	 * (post-service: PostController đã map sẵn "/posts"; friend-service: FriendController đổi thành "/friends" cho
	 * khớp, xem comment ở đó).
	 * <p>
	 * notification-service, interaction-service CHƯA có controller cho client (khung rỗng,
	 * xem docs/ARCHITECTURE.md mục 8) nên route của chúng hiện chỉ chuyển request tới rồi service trả 404 - route
	 * có sẵn, không phải chờ thêm việc gateway khi các service đó có nghiệp vụ thật.
	 * <p>
	 * workflow-orchestrator không có API cho client (chỉ có /internal/... của service khác gọi nó và job worker) nên
	 * KHÔNG có route ở đây - route qua gateway chỉ dành cho API hướng client.
	 */
	@Bean
	public RouteLocator routeConfig(RouteLocatorBuilder builder) {
		return builder.routes()
				.route("user-service", r -> r.path("/users/**")
						.filters(f -> f.circuitBreaker(c -> c.setName("user-service-cb").setFallbackUri("forward:/fallback")))
						.uri("lb://user-service"))
				.route("post-service", r -> r.path("/posts/**")
						.filters(f -> f.circuitBreaker(c -> c.setName("post-service-cb").setFallbackUri("forward:/fallback")))
						.uri("lb://post-service"))
				.route("friend-service", r -> r.path("/friends/**")
						.filters(f -> f.circuitBreaker(c -> c.setName("friend-service-cb").setFallbackUri("forward:/fallback")))
						.uri("lb://friend-service"))
				.route("feed-service", r -> r.path("/feeds/**")
						.filters(f -> f.circuitBreaker(c -> c.setName("feed-service-cb").setFallbackUri("forward:/fallback")))
						.uri("lb://feed-service"))
				// comment-service theo spec API 1.3.3 (/api/v1/...), không theo quy ước /<tên số nhiều>/**. Path bình luận
				// theo bài viết nằm dưới /api/v1/posts/{postId}/comments nhưng thuộc comment-service, không phải post-service.
				.route("comment-service", r -> r.path("/api/v1/comments/**", "/api/v1/posts/*/comments",
						"/api/v1/posts/*/comments/**")
						.filters(f -> f.circuitBreaker(c -> c.setName("comment-service-cb").setFallbackUri("forward:/fallback")))
						.uri("lb://comment-service"))
				.route("notification-service", r -> r.path("/notifications/**")
						.filters(f -> f.circuitBreaker(c -> c.setName("notification-service-cb").setFallbackUri("forward:/fallback")))
						.uri("lb://notification-service"))
				.route("interaction-service", r -> r.path("/interactions/**")
						.filters(f -> f.circuitBreaker(c -> c.setName("interaction-service-cb").setFallbackUri("forward:/fallback")))
						.uri("lb://interaction-service"))
				.build();
	}


	//Aspect order resilience4j pattern: 
	// Bulkhead(
	// 	TimeLimiter(
	// 	   RateLimiter(
	// 		  CircuitBreaker(
	// 			  Retry(
	// 				  business logic
	// 			  )
	// 		  )
	// 	   )
	// 	)
	//  )

	@Bean
	public Customizer<ReactiveResilience4JCircuitBreakerFactory> defaultCustomizer() {
		return factory -> factory.configureDefault(id -> new Resilience4JConfigBuilder(id)
				.circuitBreakerConfig(CircuitBreakerConfig.ofDefaults())
				.timeLimiterConfig(TimeLimiterConfig.custom().timeoutDuration(Duration.ofSeconds(4)).build()).build());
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
