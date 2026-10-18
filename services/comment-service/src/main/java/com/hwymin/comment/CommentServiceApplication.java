package com.hwymin.comment;

import com.hwymin.comment.domain.entity.Comment;
import com.hwymin.comment.domain.repository.CommentRepository;
import com.hwymin.messaging.outbox.OutboxConfiguration;
import com.hwymin.messaging.outbox.OutboxEvent;
import com.hwymin.messaging.outbox.OutboxEventRepository;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication
// Producer: phát comment.comment.created.v1 qua outbox, giống post-service.
// TODO(Bài 7): khi nghe event post.* thì thêm InboxConfiguration + ConsumedEvent/ConsumedEventRepository như feed-service.
@Import(OutboxConfiguration.class)
@EntityScan(basePackageClasses = { Comment.class, OutboxEvent.class })
@EnableJpaRepositories(basePackageClasses = { CommentRepository.class, OutboxEventRepository.class })
public class CommentServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(CommentServiceApplication.class, args);
	}
}
