package com.hwymin.user.application.usecase;

import com.hwymin.messaging.outbox.OutboxRecorder;
import com.hwymin.user.domain.event.PasswordResetRequestedPayload;
import com.hwymin.user.domain.event.VerificationRequestedPayload;
import com.hwymin.user.domain.repository.OtpRepository;
import com.hwymin.user.domain.repository.OtpRepository.Purpose;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/**
 * Cấp một OTP gửi qua email: sinh mã, ghi outbox (notification-service gửi email), lưu mã vào Redis.
 * Không có endpoint riêng: đăng ký, gửi lại mã và quên mật khẩu gọi nó, và nó tham gia transaction của bên gọi.
 */
@Service
public class IssueOtpUseCase {

	static final String VERIFICATION_EVENT = "user.verification.requested.v1";
	static final String PASSWORD_RESET_EVENT = "user.passwordreset.requested.v1";
	static final Duration TTL = Duration.ofMinutes(5);
	static final Duration RESEND_COOLDOWN = Duration.ofSeconds(60);

	private static final SecureRandom RANDOM = new SecureRandom();

	private final OtpRepository otps;
	private final OutboxRecorder outbox;

	public IssueOtpUseCase(OtpRepository otps, OutboxRecorder outbox) {
		this.otps = otps;
		this.outbox = outbox;
	}

	/**
	 * @return false nếu email này vừa được gửi mã cùng mục đích trong {@link #RESEND_COOLDOWN} (không làm gì)
	 * <p>
	 * Redis không tham gia transaction của Postgres, nên xét khi transaction rollback:
	 * <ul>
	 * <li>Lưu Redis lỗi: exception làm rollback cả dữ liệu lẫn outbox, không có email nào được gửi. Sạch.</li>
	 * <li>Commit lỗi sau khi đã lưu Redis: còn lại mã + cooldown không kèm email, tự hết hạn (5 phút / 60 giây).
	 * Lúc đăng ký thì key thuộc một userId không tồn tại, vô hại; các trường hợp khác user chờ hết cooldown rồi gửi lại.</li>
	 * </ul>
	 */
	@Transactional
	public boolean issue(UUID userId, String email, Purpose purpose) {
		if (!otps.tryStartResendCooldown(userId, purpose, RESEND_COOLDOWN)) {
			return false;
		}
		String code = String.format("%06d", RANDOM.nextInt(1_000_000));
		Instant expiresAt = Instant.now().plus(TTL);
		switch (purpose) {
			case EMAIL_VERIFICATION -> outbox.record("user", userId.toString(), VERIFICATION_EVENT, userId.toString(),
					new VerificationRequestedPayload(userId, email, code, expiresAt));
			case PASSWORD_RESET -> outbox.record("user", userId.toString(), PASSWORD_RESET_EVENT, userId.toString(),
					new PasswordResetRequestedPayload(userId, email, code, expiresAt));
		}
		otps.save(userId, purpose, code, TTL);
		return true;
	}
}
