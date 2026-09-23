package com.hwymin.interaction;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// Khung TỐI THIỂU: sơ đồ MSS_G7 ghi "PORT / DB TBD" cho service này. Chưa có datasource/Flyway/Kafka/entity nào -
// thêm đầy đủ theo đúng mẫu các service khác (xem FriendServiceApplication) khi cổng và DB được quyết định thật.
@SpringBootApplication
public class InteractionServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(InteractionServiceApplication.class, args);
	}
}
