package com.hwymin.post;

import com.hwymin.messaging.outbox.OutboxConfiguration;
import com.hwymin.messaging.outbox.OutboxEvent;
import com.hwymin.messaging.outbox.OutboxEventRepository;
import com.hwymin.post.domain.entity.Post;
import com.hwymin.post.domain.repository.PostRepository;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication
// Producer: bật OutboxRecorder + OutboxPublisher. Service phát event thì import; service chỉ nhận event thì không.
@Import(OutboxConfiguration.class)
// Khai báo tường minh entity/repository của CHÍNH service + của outbox (thư viện không tự quét vào service).
// Cố ý không kéo package inbox của thư viện vào: service này không nhận event nên không có consumed_event.
@EntityScan(basePackageClasses = { Post.class, OutboxEvent.class })
@EnableJpaRepositories(basePackageClasses = { PostRepository.class, OutboxEventRepository.class })
public class PostServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(PostServiceApplication.class, args);
	}
}
