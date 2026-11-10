package com.hwymin.interaction;

import com.hwymin.interaction.domain.entity.Reaction;
import com.hwymin.interaction.domain.repository.ReactionRepository;
import com.hwymin.messaging.outbox.OutboxConfiguration;
import com.hwymin.messaging.outbox.OutboxEvent;
import com.hwymin.messaging.outbox.OutboxEventRepository;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication
@ConfigurationPropertiesScan
@Import(OutboxConfiguration.class)
@EntityScan(basePackageClasses = { Reaction.class, OutboxEvent.class })
@EnableJpaRepositories(basePackageClasses = { ReactionRepository.class, OutboxEventRepository.class })
public class InteractionServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(InteractionServiceApplication.class, args);
	}
}
