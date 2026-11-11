package com.hwymin.orchestrator;

import com.hwymin.messaging.dlt.DeadLetterConfiguration;
import com.hwymin.messaging.inbox.ConsumedEvent;
import com.hwymin.messaging.inbox.ConsumedEventRepository;
import com.hwymin.messaging.inbox.InboxConfiguration;
import com.hwymin.orchestrator.config.BackfillProperties;
import io.camunda.client.annotation.Deployment;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication
// Scan only this service's client package: messaging-e2e runs several services in one JVM.
@EnableFeignClients(basePackages = "com.hwymin.orchestrator.infrastructure.client")
@Import({ InboxConfiguration.class, DeadLetterConfiguration.class })
@EntityScan(basePackageClasses = ConsumedEvent.class)
@EnableJpaRepositories(basePackageClasses = ConsumedEventRepository.class)
@EnableConfigurationProperties(BackfillProperties.class)
@Deployment(resources = "classpath:bpmn/friend-backfill.bpmn")
public class WorkflowOrchestratorApplication {

	public static void main(String[] args) {
		SpringApplication.run(WorkflowOrchestratorApplication.class, args);
	}
}
