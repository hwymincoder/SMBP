package com.hwymin.user.infrastructure.persistence;

import com.hwymin.user.domain.repository.OtpRepository;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * OTP trong Redis:
 * <ul>
 * <li>{@code user:otp:{verify|reset}:{userId}} - hash {code = sha256(otp), attempts}, TTL = thời hạn OTP</li>
 * <li>{@code user:otp:{verify|reset}:cooldown:{userId}} - chỉ để chặn gửi lại quá nhanh, TTL = cooldown</li>
 * </ul>
 * Chỉ lưu SHA-256 của mã: đọc được Redis (dev thường không đặt mật khẩu) cũng không lấy được mã.
 * Key theo userId chứ không theo email: đăng ký trùng email (bị từ chối) không thể ghi đè OTP của người đang chờ xác minh.
 */
@Component
public class RedisOtpRepository implements OtpRepository {

	// Một script = một lệnh nguyên tử: không có lúc nào key tồn tại mà chưa có TTL.
	private static final RedisScript<Long> SAVE = new DefaultRedisScript<>("""
			redis.call('DEL', KEYS[1])
			redis.call('HSET', KEYS[1], 'code', ARGV[1], 'attempts', '0')
			redis.call('PEXPIRE', KEYS[1], ARGV[2])
			return 1
			""", Long.class);

	// Phải kiểm tra EXISTS trước: HINCRBY trên key vừa hết hạn sẽ TẠO LẠI key đó mà không có TTL (sống mãi).
	@SuppressWarnings("rawtypes")
	private static final RedisScript<List> ATTEMPT = new DefaultRedisScript<>("""
			if redis.call('EXISTS', KEYS[1]) == 0 then
			  return nil
			end
			local attempts = redis.call('HINCRBY', KEYS[1], 'attempts', 1)
			return { redis.call('HGET', KEYS[1], 'code'), tostring(attempts) }
			""", List.class);

	private final StringRedisTemplate redis;

	public RedisOtpRepository(StringRedisTemplate redis) {
		this.redis = redis;
	}

	@Override
	public void save(UUID userId, Purpose purpose, String code, Duration ttl) {
		redis.execute(SAVE, List.of(codeKey(userId, purpose)), hash(code), String.valueOf(ttl.toMillis()));
	}

	@Override
	public Optional<Attempt> recordAttempt(UUID userId, Purpose purpose, String code) {
		List<?> result = redis.execute(ATTEMPT, List.of(codeKey(userId, purpose)));
		if (result == null || result.size() < 2) {
			return Optional.empty();
		}
		// So sánh thời gian hằng: không để lộ số ký tự đúng qua thời gian phản hồi.
		boolean matches = MessageDigest.isEqual(hash(code).getBytes(StandardCharsets.US_ASCII),
				((String) result.get(0)).getBytes(StandardCharsets.US_ASCII));
		return Optional.of(new Attempt(matches, Long.parseLong((String) result.get(1))));
	}

	@Override
	public void delete(UUID userId, Purpose purpose) {
		redis.delete(codeKey(userId, purpose));
	}

	@Override
	public boolean tryStartResendCooldown(UUID userId, Purpose purpose, Duration cooldown) {
		return Boolean.TRUE.equals(redis.opsForValue().setIfAbsent(cooldownKey(userId, purpose), "1", cooldown));
	}

	private static String hash(String code) {
		try {
			return HexFormat.of().formatHex(
					MessageDigest.getInstance("SHA-256").digest(code.getBytes(StandardCharsets.UTF_8)));
		}
		catch (NoSuchAlgorithmException ex) {
			throw new IllegalStateException("SHA-256 is always available on the JVM", ex);
		}
	}

	private static String codeKey(UUID userId, Purpose purpose) {
		return "user:otp:" + prefix(purpose) + ":" + userId;
	}

	private static String cooldownKey(UUID userId, Purpose purpose) {
		return "user:otp:" + prefix(purpose) + ":cooldown:" + userId;
	}

	private static String prefix(Purpose purpose) {
		return switch (purpose) {
			case EMAIL_VERIFICATION -> "verify";
			case PASSWORD_RESET -> "reset";
		};
	}
}
