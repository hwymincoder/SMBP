package com.hwymin.user.domain.repository;

import java.time.Duration;
import java.util.Optional;
import java.util.UUID;

/**
 * Nơi giữ OTP (xác minh email, đặt lại mật khẩu). Mỗi {@link Purpose} có mã, số lần thử và cooldown riêng. Hiện là Redis ({@code infrastructure/persistence/RedisOtpRepository}), mã được lưu dạng
 * hash - cách lưu là việc của bản cài đặt, use case chỉ đưa vào và so khớp mã gốc.
 * <p>
 * Là interface ở domain vì ArchitectureTest cấm {@code application/} phụ thuộc {@code infrastructure/}, và để use case
 * không biết key, TTL hay lệnh Redis - cùng mẫu với FeedBackfillRepository / FeedBackfillJdbcRepository của feed-service.
 */
public interface OtpRepository {

	/** Mục đích của mã: mã xác minh email không dùng được để đặt lại mật khẩu và ngược lại. */
	enum Purpose {
		EMAIL_VERIFICATION, PASSWORD_RESET
	}

	/** Kết quả một lần thử: mã có khớp không, và số lần thử ĐÃ tính cả lần này. */
	record Attempt(boolean matches, long attempts) {
	}

	/** Ghi đè OTP cũ (nếu có), đưa số lần thử về 0, tự hết hạn sau {@code ttl}. */
	void save(UUID userId, Purpose purpose, String code, Duration ttl);

	/** Tăng số lần thử (nguyên tử) rồi so khớp {@code code}. Rỗng nếu không có OTP (chưa gửi hoặc đã hết hạn). */
	Optional<Attempt> recordAttempt(UUID userId, Purpose purpose, String code);

	void delete(UUID userId, Purpose purpose);

	/** true = được gửi và cooldown bắt đầu từ bây giờ; false = vẫn đang trong cooldown. */
	boolean tryStartResendCooldown(UUID userId, Purpose purpose, Duration cooldown);
}
