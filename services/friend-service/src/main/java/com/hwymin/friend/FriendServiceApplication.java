package com.hwymin.friend;

import com.hwymin.friend.domain.entity.Friendship;
import com.hwymin.friend.domain.repository.FriendshipRepository;
import com.hwymin.messaging.outbox.OutboxConfiguration;
import com.hwymin.messaging.outbox.OutboxEvent;
import com.hwymin.messaging.outbox.OutboxEventRepository;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication
@Import(OutboxConfiguration.class)
@EntityScan(basePackageClasses = { Friendship.class, OutboxEvent.class })
@EnableJpaRepositories(basePackageClasses = { FriendshipRepository.class, OutboxEventRepository.class })
public class FriendServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(FriendServiceApplication.class, args);
	}
}
