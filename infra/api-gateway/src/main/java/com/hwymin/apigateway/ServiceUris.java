package com.hwymin.apigateway;

import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * Địa chỉ của từng service đích cho các route.
 *
 * <p>Mặc định {@code lb://<tên>}: tìm qua Eureka (chạy local bằng IntelliJ, Docker Compose).
 * Trên Kubernetes đặt {@code gateway.services.<tên>=http://<tên>:<cổng>} (env
 * {@code GATEWAY_SERVICES_USER_SERVICE=...} hoặc ConfigMap): DNS của Service K8s thay cho Eureka.
 */
@Component
public class ServiceUris {

	private final Environment environment;

	public ServiceUris(Environment environment) {
		this.environment = environment;
	}

	public String uri(String serviceName) {
		return environment.getProperty("gateway.services." + serviceName, "lb://" + serviceName);
	}
}
