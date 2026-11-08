package com.hwymin.feed;

import com.hwymin.feed.domain.entity.Follower;
import com.hwymin.feed.domain.repository.FollowerRepository;
import com.hwymin.messaging.dlt.DeadLetterConfiguration;
import com.hwymin.messaging.inbox.ConsumedEvent;
import com.hwymin.messaging.inbox.ConsumedEventRepository;
import com.hwymin.messaging.inbox.InboxConfiguration;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@ConfigurationPropertiesScan
@EnableScheduling
@Import({ InboxConfiguration.class, DeadLetterConfiguration.class })
@EntityScan(basePackageClasses = { Follower.class, ConsumedEvent.class })
@EnableJpaRepositories(basePackageClasses = { FollowerRepository.class, ConsumedEventRepository.class })
public class FeedServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(FeedServiceApplication.class, args);
	}
}
