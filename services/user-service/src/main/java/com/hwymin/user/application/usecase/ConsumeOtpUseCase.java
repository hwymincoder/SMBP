package com.hwymin.user.application.usecase;

import com.hwymin.user.application.exception.InvalidOtpException;
import com.hwymin.user.application.exception.OtpExpiredException;
import com.hwymin.user.application.exception.TooManyAttemptsException;
import com.hwymin.user.domain.repository.OtpRepository;
import com.hwymin.user.domain.repository.OtpRepository.Purpose;
import org.springframework.stereotype.Service;

import java.util.UUID;

/**
 * Kiểm một OTP và xoá nó khi đúng (mỗi mã chỉ dùng được một lần). Không có endpoint riêng: xác minh email và đặt lại
 * mật khẩu gọi nó. Số lần thử nằm trong Redis nên exception của bên gọi không làm mất lần thử sai.
 */
@Service
public class ConsumeOtpUseCase {

	/** Mã 6 số = 10^6 khả năng; 5 lần thử mỗi mã khiến đoán mò gần như không thể. */
	static final int MAX_ATTEMPTS = 5;

	private final OtpRepository otps;

	public ConsumeOtpUseCase(OtpRepository otps) {
		this.otps = otps;
	}

	/**
	 * Mã bị xoá trước khi bên gọi commit; nếu commit lỗi thì mã mất mà thay đổi chưa lưu - user xin mã mới, không hại.
	 *
	 * @throws OtpExpiredException      chưa gửi mã hoặc mã đã hết hạn
	 * @throws TooManyAttemptsException vượt {@link #MAX_ATTEMPTS} lần thử cho mã hiện tại
	 * @throws InvalidOtpException      sai mã
	 */
	public void consume(UUID userId, Purpose purpose, String code) {
		OtpRepository.Attempt attempt = otps.recordAttempt(userId, purpose, code).orElseThrow(OtpExpiredException::new);
		if (attempt.attempts() > MAX_ATTEMPTS) {
			throw new TooManyAttemptsException();
		}
		if (!attempt.matches()) {
			throw new InvalidOtpException();
		}
		otps.delete(userId, purpose);
	}
}
