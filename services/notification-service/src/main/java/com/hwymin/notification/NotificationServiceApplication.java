package com.hwymin.notification;

import com.hwymin.messaging.dlt.DeadLetterConfiguration;
import com.hwymin.messaging.inbox.ConsumedEvent;
import com.hwymin.messaging.inbox.ConsumedEventRepository;
import com.hwymin.messaging.inbox.InboxConfiguration;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
// Scan only this service's client package: messaging-e2e runs several services in one JVM.
@EnableFeignClients(basePackages = "com.hwymin.notification.infrastructure.client")
@EnableScheduling
@Import({ InboxConfiguration.class, DeadLetterConfiguration.class })
@EntityScan(basePackageClasses = ConsumedEvent.class)
@EnableJpaRepositories(basePackageClasses = ConsumedEventRepository.class)
public class NotificationServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(NotificationServiceApplication.class, args);
	}
}
