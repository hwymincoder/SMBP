package com.hwymin.configserver;

import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.mock.env.MockEnvironment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowable;

/**
 * Kiểm tra {@link EncryptKeyGuard}: hai nhóm test.
 * <ul>
 *   <li>Logic của guard, không cần Spring context, chạy tức thì và không phụ thuộc máy chạy test
 *       ({@link MockEnvironment} không có biến môi trường hệ thống).</li>
 *   <li>Khởi động app thật để chứng minh guard được nối vào và thực sự chặn config-server khởi động.</li>
 * </ul>
 */
class EncryptKeyGuardTest {

	/** Khoá thử 36 ký tự, không phải secret. */
	private static final String VALID_KEY = "test-only-key-0123456789-abcdefghijk";

	// ---------------------------------------------------------------- logic (không cần context)

	@Test
	void acceptsKeyOfExactlyMinimumLength() {
		assertThatCode(() -> guardFor("k".repeat(EncryptKeyGuard.MIN_LENGTH)).afterPropertiesSet())
				.doesNotThrowAnyException();
	}

	@Test
	void rejectsKeyOneCharacterBelowMinimum() {
		assertThatThrownBy(() -> guardFor("k".repeat(EncryptKeyGuard.MIN_LENGTH - 1)).afterPropertiesSet())
				.isInstanceOf(IllegalStateException.class).hasMessageContaining("ENCRYPT_KEY");
	}

	@Test
	void rejectsMissingKey() {
		assertThatThrownBy(() -> new EncryptKeyGuard(new MockEnvironment()).afterPropertiesSet())
				.isInstanceOf(IllegalStateException.class).hasMessageContaining("ENCRYPT_KEY");
	}

	@Test
	void rejectsBlankKey() {
		assertThatThrownBy(() -> guardFor("   ").afterPropertiesSet())
				.isInstanceOf(IllegalStateException.class).hasMessageContaining("ENCRYPT_KEY");
	}

	@Test
	void rejectsUnresolvedPlaceholder() {
		// Đây chính là lỗ hổng gốc: thiếu biến môi trường thì Spring giữ nguyên chuỗi này và dùng làm khoá.
		assertThatThrownBy(() -> guardFor("${ENCRYPT_KEY}").afterPropertiesSet())
				.isInstanceOf(IllegalStateException.class).hasMessageContaining("ENCRYPT_KEY");
	}

	@Test
	void messageNeverContainsTheKey() {
		String secret = "tooShortSecret1";
		Throwable thrown = catchThrowable(() -> guardFor(secret).afterPropertiesSet());

		assertThat(thrown).isInstanceOf(IllegalStateException.class);
		assertThat(thrown.getMessage()).doesNotContain(secret).contains("ENCRYPT_KEY");
	}

	// ---------------------------------------------------------------- app thật

	@Test
	void validKeyStartsTheApplication() {
		try (ConfigurableApplicationContext context = start(VALID_KEY)) {
			assertThat(context.isActive()).isTrue();
		}
	}

	@Test
	void unresolvedPlaceholderStopsTheApplication() {
		assertStartupIsRefused("${ENCRYPT_KEY}", null);
	}

	@Test
	void emptyKeyStopsTheApplication() {
		assertStartupIsRefused("", null);
	}

	@Test
	void shortKeyStopsTheApplicationWithoutLeakingIt() {
		assertStartupIsRefused("tinyKey123", "tinyKey123");
	}

	// ---------------------------------------------------------------- helpers

	private static EncryptKeyGuard guardFor(String key) {
		return new EncryptKeyGuard(new MockEnvironment().withProperty(EncryptKeyGuard.PROPERTY, key));
	}

	/**
	 * Khởi động config-server thật với cấu hình test riêng và encrypt.key truyền qua command line.
	 * Bỏ nguồn biến môi trường hệ thống và cấu hình local để ENCRYPT_KEY thật không làm "${ENCRYPT_KEY}" tự phân
	 * giải, khiến ca placeholder chưa phân giải thành không xác định.
	 */
	private static ConfigurableApplicationContext start(String encryptKey) {
		StandardEnvironment environment = new StandardEnvironment();
		environment.getPropertySources().remove(StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME);
		return new SpringApplicationBuilder(ConfigServerApplication.class)
				.web(WebApplicationType.SERVLET)
				.environment(environment)
				.run("--server.port=0",
						"--spring.config.location=classpath:encrypt-key-guard.properties",
						"--spring.cloud.config.server.git.clone-on-start=false",
						"--encrypt.key=" + encryptKey);
	}

	private static void assertStartupIsRefused(String encryptKey, String secretThatMustNotLeak) {
		Throwable thrown = catchThrowable(() -> start(encryptKey).close());

		assertThat(thrown).as("application must refuse to start").isNotNull();
		Throwable root = thrown;
		for (Throwable t = thrown; t != null; t = t.getCause()) {
			root = t;
			if (secretThatMustNotLeak != null) {
				assertThat(String.valueOf(t.getMessage())).doesNotContain(secretThatMustNotLeak);
			}
		}
		assertThat(root).isInstanceOf(IllegalStateException.class).hasMessageContaining("ENCRYPT_KEY");
	}
}
