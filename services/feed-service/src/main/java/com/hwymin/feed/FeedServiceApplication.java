package com.hwymin.feed;

import com.hwymin.feed.domain.entity.FeedEntry;
import com.hwymin.feed.domain.entity.Follower;
import com.hwymin.feed.domain.repository.FeedEntryRepository;
import com.hwymin.feed.domain.repository.FollowerRepository;
import com.hwymin.messaging.inbox.ConsumedEvent;
import com.hwymin.messaging.inbox.ConsumedEventRepository;
import com.hwymin.messaging.inbox.InboxConfiguration;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication
// Consumer: bật InboxGuard. Service chỉ nhận event nên KHÔNG import OutboxConfiguration.
@Import(InboxConfiguration.class)
// Chỉ khai báo entity/repository của feeddb + inbox. Cố ý không có package outbox: feeddb không có outbox_event.
@EntityScan(basePackageClasses = { Follower.class, FeedEntry.class, ConsumedEvent.class })
@EnableJpaRepositories(basePackageClasses = { FollowerRepository.class, FeedEntryRepository.class,
		ConsumedEventRepository.class })
public class FeedServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(FeedServiceApplication.class, args);
	}
}
