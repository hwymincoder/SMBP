package com.hwymin.post;

import com.hwymin.messaging.outbox.OutboxConfiguration;
import com.hwymin.messaging.outbox.OutboxEvent;
import com.hwymin.messaging.outbox.OutboxEventRepository;
import com.hwymin.post.domain.entity.Post;
import com.hwymin.post.domain.repository.PostRepository;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication
@ConfigurationPropertiesScan
// Scan only this service's client package: messaging-e2e runs several services in one JVM.
@EnableFeignClients(basePackages = "com.hwymin.post.infrastructure.client")
@Import(OutboxConfiguration.class)
@EntityScan(basePackageClasses = { Post.class, OutboxEvent.class })
@EnableJpaRepositories(basePackageClasses = { PostRepository.class, OutboxEventRepository.class })
public class PostServiceApplication {

		public static void main(String[] args) {
			SpringApplication.run(PostServiceApplication.class, args);
		}
}
