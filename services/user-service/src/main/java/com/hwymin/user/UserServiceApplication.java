package com.hwymin.user;

import com.hwymin.messaging.dlt.DeadLetterConfiguration;
import com.hwymin.messaging.outbox.OutboxConfiguration;
import com.hwymin.messaging.outbox.OutboxEvent;
import com.hwymin.messaging.outbox.OutboxEventRepository;
import com.hwymin.user.domain.entity.User;
import com.hwymin.user.domain.repository.UserRepository;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication
// Producer: phát event OTP cho notification-service gửi email. Consumer friend.friendship.created.v1 KHÔNG cần inbox:
// đặt user_type = EXISTING làm lại bao nhiêu lần kết quả vẫn vậy (idempotent).
@ConfigurationPropertiesScan
// Scan only this service's client package: messaging-e2e runs several services in one JVM.
@EnableFeignClients(basePackages = "com.hwymin.user.infrastructure.client")
@Import({ OutboxConfiguration.class, DeadLetterConfiguration.class })
// Entity/repository của userdb + outbox, theo mẫu PostServiceApplication.
@EntityScan(basePackageClasses = { User.class, OutboxEvent.class })
@EnableJpaRepositories(basePackageClasses = { UserRepository.class, OutboxEventRepository.class })
public class UserServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(UserServiceApplication.class, args);
	}
}
