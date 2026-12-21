package com.hwymin.post.infrastructure.client;

import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Import;

/**
 * Smallest Spring Boot context that wires the Feign client the same way the real service does (auto-configured
 * Feign, Jackson converters, LoadBalancer), without a database. Everything that needs Postgres is excluded by name.
 */
@SpringBootConfiguration
@EnableAutoConfiguration(excludeName = {
		"org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration",
		"org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration",
		"org.springframework.boot.data.jpa.autoconfigure.DataJpaRepositoriesAutoConfiguration",
		"org.springframework.boot.flyway.autoconfigure.FlywayAutoConfiguration" })
@EnableFeignClients(basePackages = "com.hwymin.post.infrastructure.client")
@Import(FriendServiceClient.class)
class FriendFeignTestApplication {

		/** Properties shared by both test classes: no config-server, no Eureka registration. */
		static final String[] COMMON_PROPERTIES = {
				"spring.cloud.config.enabled=false",
				"spring.config.import=",
				"eureka.client.enabled=false",
				"spring.main.web-application-type=none",
				"spring.cloud.openfeign.client.config.friend-service.read-timeout=500" };
}
