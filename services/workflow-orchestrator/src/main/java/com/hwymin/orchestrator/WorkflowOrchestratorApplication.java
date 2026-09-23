package com.hwymin.orchestrator;

import com.hwymin.orchestrator.config.BackfillProperties;
import com.hwymin.messaging.inbox.ConsumedEvent;
import com.hwymin.messaging.inbox.ConsumedEventRepository;
import com.hwymin.messaging.inbox.InboxConfiguration;
import io.camunda.client.annotation.Deployment;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication
// Nhận event: bật InboxGuard. Service này không phát event nên KHÔNG import OutboxConfiguration.
@Import(InboxConfiguration.class)
@EntityScan(basePackageClasses = ConsumedEvent.class)
@EnableJpaRepositories(basePackageClasses = ConsumedEventRepository.class)
@EnableConfigurationProperties(BackfillProperties.class)
// Deploy BPMN lúc khởi động. Quy trình nằm trong repo cùng code các worker của nó, nên hai thứ luôn cùng phiên bản.
@Deployment(resources = "classpath:bpmn/friend-backfill.bpmn")
public class WorkflowOrchestratorApplication {

	public static void main(String[] args) {
		SpringApplication.run(WorkflowOrchestratorApplication.class, args);
	}
}
