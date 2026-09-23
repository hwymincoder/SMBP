package com.hwymin.configserver;

import org.springframework.beans.factory.InitializingBean;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * Chặn config-server khởi động khi {@code encrypt.key} không hợp lệ: thiếu, rỗng, còn là placeholder chưa phân giải,
 * hoặc ngắn hơn {@value #MIN_LENGTH} ký tự. Chỉ áp dụng cho config-server nên nằm ở đây, không đưa vào hwymin-core.
 * <p>
 * <b>Vì sao phải có guard riêng.</b> {@code application.yml} khai báo {@code encrypt.key: ${ENCRYPT_KEY}} không có giá
 * trị mặc định, và ta từng tin rằng thiếu biến môi trường thì Spring sẽ báo lỗi khi khởi động. Không đúng: Spring
 * <b>im lặng</b> giữ nguyên placeholder chưa phân giải như một chuỗi thường, và config-server khởi động bình thường với
 * chính chuỗi {@code "${ENCRYPT_KEY}"} làm khoá đối xứng.
 * <p>
 * Đã đo trên Spring Boot 4.0.6 / Spring Framework 7.0.7, với {@code encrypt.key=${ENCRYPT_KEY}} và không có biến
 * ENCRYPT_KEY:
 * <ul>
 *   <li>{@code Environment.getProperty} / {@code getRequiredProperty}: ném {@code PlaceholderResolutionException};</li>
 *   <li>{@code Environment.resolvePlaceholders} (không nghiêm ngặt): trả về {@code ${ENCRYPT_KEY}};</li>
 *   <li>{@code Binder.bind(...)} (đường của {@code @ConfigurationProperties}): trả về {@code ${ENCRYPT_KEY}}.</li>
 * </ul>
 * Vì vậy guard đọc khoá bằng {@link Binder} để thấy đúng thứ mà phía mã hoá nhìn thấy, thay vì
 * {@code Environment.getProperty} (sẽ ném một lỗi khác, không phải thông báo của guard).
 * <p>
 * <b>Bằng chứng.</b> Ciphertext do một instance config-server chạy KHÔNG có biến ENCRYPT_KEY tạo ra giải mã được bằng
 * {@code Encryptors.text("${ENCRYPT_KEY}", "deadbeef")}, còn khoá rỗng hay khoá khác thì không. Nghĩa là ai cũng giải mã
 * được mọi thứ instance đó mã hoá. Đặt biến rỗng thì khác và an toàn hơn ({@code /encrypt} trả HTTP 500).
 * <p>
 * <b>Bài học chung:</b> một {@code ${VAR}} không có giá trị mặc định trong file yml <b>không</b> bảo đảm fail-fast khi
 * thiếu biến. Với bất kỳ giá trị nhạy cảm nào, phải kiểm tra tường minh (như ở đây).
 * <p>
 * Thông báo lỗi chỉ nêu lý do và cách sửa, TUYỆT ĐỐI không in giá trị khoá (kể cả khi khoá quá ngắn) và không in độ dài
 * của nó. Nếu sau này chuyển sang keystore ({@code encrypt.key-store.*}) thì phải sửa hoặc bỏ guard này.
 */
@Component
public class EncryptKeyGuard implements InitializingBean {

	static final String PROPERTY = "encrypt.key";

	/** {@code openssl rand -base64 32} cho ra 44 ký tự; khoá cũ đã bị lộ chỉ có 16. */
	static final int MIN_LENGTH = 32;

	private static final String HOW_TO_FIX = "Set the ENCRYPT_KEY environment variable to a random key of at least "
			+ MIN_LENGTH + " characters (generate one with: openssl rand -base64 32). "
			+ "With Docker Compose, put it in docker/.env - see docker/README.md.";

	private final Environment environment;

	public EncryptKeyGuard(Environment environment) {
		this.environment = environment;
	}

	@Override
	public void afterPropertiesSet() {
		String key = Binder.get(environment).bind(PROPERTY, String.class).orElse(null);
		String problem = problemWith(key);
		if (problem != null) {
			throw new IllegalStateException(problem + " " + HOW_TO_FIX);
		}
	}

	/** Trả về lý do khoá không hợp lệ, hoặc {@code null} nếu hợp lệ. Không bao giờ chứa giá trị khoá. */
	static String problemWith(String key) {
		if (key == null || key.isBlank()) {
			return "config-server refuses to start: " + PROPERTY + " is not set or is blank.";
		}
		if (key.startsWith("${")) {
			return "config-server refuses to start: " + PROPERTY
					+ " is an unresolved placeholder (the ENCRYPT_KEY environment variable is not set).";
		}
		if (key.length() < MIN_LENGTH) {
			return "config-server refuses to start: " + PROPERTY + " is shorter than " + MIN_LENGTH + " characters.";
		}
		return null;
	}
}
