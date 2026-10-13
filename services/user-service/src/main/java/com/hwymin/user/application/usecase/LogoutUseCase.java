package com.hwymin.user.application.usecase;

import com.hwymin.user.application.token.TokenService;
import com.hwymin.user.domain.repository.RefreshTokenRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class LogoutUseCase {

	private final RefreshTokenRepository refreshTokens;

	public LogoutUseCase(RefreshTokenRepository refreshTokens) {
		this.refreshTokens = refreshTokens;
	}

	/**
	 * Thu hồi refresh token của phiên này. Idempotent: token không tồn tại / đã thu hồi thì không làm gì.
	 * Access token đang cầm vẫn dùng được tới khi hết hạn (tối đa 15 phút) - đánh đổi của JWT không trạng thái.
	 */
	@Transactional
	public void logout(String refreshToken) {
		refreshTokens.findByTokenHash(TokenService.hash(refreshToken)).ifPresent(t -> t.revoke(Instant.now()));
	}
}
