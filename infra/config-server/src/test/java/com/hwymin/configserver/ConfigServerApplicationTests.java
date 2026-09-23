package com.hwymin.configserver;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Boot full context nhưng KHÔNG clone git repo config (private, cần credential + network), để CI không có
 * credential vẫn xanh. clone-on-start=false thì JGit chỉ chạm repo khi có request đầu tiên.
 * <p>
 * encrypt.key trong application.yml đọc từ ${ENCRYPT_KEY} (không có default) nên test cấp một khoá giả, và khoá này
 * phải qua được {@link EncryptKeyGuard} (>= 32 ký tự). Các ca khoá sai xem {@link EncryptKeyGuardTest}.
 */
@SpringBootTest(properties = {
		"spring.cloud.config.server.git.clone-on-start=false",
		"encrypt.key=test-only-not-a-secret-0123456789"
})
class ConfigServerApplicationTests {

	@Test
	void contextLoads() {
	}

}
