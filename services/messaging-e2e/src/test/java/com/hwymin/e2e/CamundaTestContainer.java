package com.hwymin.e2e;

import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.images.builder.Transferable;
import org.yaml.snakeyaml.Yaml;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Container Camunda 8.9 dựng từ CHÍNH docker/compose.workflow.yml (image, biến môi trường, cấu hình H2), để test chạy
 * đúng thứ mà nhóm workflow chạy ở máy dev và không có bản sao cấu hình thứ hai để lệch nhau.
 */
final class CamundaTestContainer {

	private static final Pattern PLACEHOLDER = Pattern.compile("\\$\\{[A-Za-z0-9_]+:-([^}]*)}");

	private CamundaTestContainer() {
	}

	@SuppressWarnings("unchecked")
	static GenericContainer<?> create() throws IOException {
		Path compose = Path.of("..", "..", "docker", "compose.workflow.yml").toAbsolutePath().normalize();
		Map<String, Object> yaml = new Yaml().load(Files.readString(compose));

		Map<String, Object> zeebe = (Map<String, Object>) ((Map<String, Object>) yaml.get("services")).get("zeebe");
		Map<String, String> environment = new LinkedHashMap<>();
		((Map<String, Object>) zeebe.get("environment"))
				.forEach((name, value) -> environment.put(name, String.valueOf(value)));
		String config = resolveDefaults(((Map<String, String>) ((Map<String, Object>) yaml.get("configs"))
				.get("zeebe-config")).get("content"));

		return new GenericContainer<>(resolveDefaults((String) zeebe.get("image")))
				.withExposedPorts(26500, 8080, 9600)
				.withEnv(environment)
				.withCopyToContainer(Transferable.of(config), "/usr/local/camunda/config/application.yaml")
				.waitingFor(Wait.forHttp("/actuator/health/readiness").forPort(9600).forStatusCode(200)
						.withStartupTimeout(Duration.ofMinutes(3)));
	}

	/** Thay ${BIEN:-mặc định} bằng giá trị mặc định, đúng như compose sẽ làm khi không có docker/.env. */
	private static String resolveDefaults(String text) {
		return PLACEHOLDER.matcher(text).replaceAll(match -> java.util.regex.Matcher.quoteReplacement(match.group(1)));
	}
}
