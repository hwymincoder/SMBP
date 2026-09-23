package com.hwymin.notification;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// Khung rỗng: chưa có entity/repository/inbox nào. Service này chỉ NHẬN event (không phát), nên khi viết use case
// thật: @Import(InboxConfiguration.class) + @EntityScan/@EnableJpaRepositories, theo đúng mẫu FeedServiceApplication.
@SpringBootApplication
public class NotificationServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(NotificationServiceApplication.class, args);
	}
}
