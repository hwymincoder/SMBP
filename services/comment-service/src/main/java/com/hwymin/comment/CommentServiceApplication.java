package com.hwymin.comment;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// Khung rỗng: chưa có entity/repository/outbox/inbox nào. Sơ đồ MSS_G7 cho thấy service này vừa PHÁT
// (comment.created) vừa NHẬN (post.*) - thêm @Import(OutboxConfiguration.class)/@Import(InboxConfiguration.class)
// và @EntityScan/@EnableJpaRepositories tương ứng khi viết use case thật, theo đúng mẫu post-service/feed-service.
@SpringBootApplication
public class CommentServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(CommentServiceApplication.class, args);
	}
}
