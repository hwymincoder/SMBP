package com.hwymin.interaction;

import com.hwymin.interaction.domain.entity.Reaction;
import com.hwymin.interaction.domain.repository.ReactionRepository;
import com.hwymin.messaging.outbox.OutboxConfiguration;
import com.hwymin.messaging.outbox.OutboxEvent;
import com.hwymin.messaging.outbox.OutboxEventRepository;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication
// Scan only this service's client package: messaging-e2e runs several services in one JVM.
@EnableFeignClients(basePackages = "com.hwymin.interaction.infrastructure.client")
@Import(OutboxConfiguration.class)
@EntityScan(basePackageClasses = { Reaction.class, OutboxEvent.class })
@EnableJpaRepositories(basePackageClasses = { ReactionRepository.class, OutboxEventRepository.class })
public class InteractionServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(InteractionServiceApplication.class, args);
	}
}
