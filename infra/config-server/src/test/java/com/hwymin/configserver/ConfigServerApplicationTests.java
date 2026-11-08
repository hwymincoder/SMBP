package com.hwymin.configserver;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
		"spring.cloud.config.server.git.clone-on-start=false",
		"encrypt.key=test-only-not-a-secret-0123456789"
})
class ConfigServerApplicationTests {

	@Test
	void contextLoads() {
	}

}
