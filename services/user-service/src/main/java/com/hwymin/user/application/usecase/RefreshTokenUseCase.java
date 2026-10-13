package com.hwymin.user.application.usecase;

import com.hwymin.user.application.exception.AccountDisabledException;
import com.hwymin.user.application.exception.InvalidRefreshTokenException;
import com.hwymin.user.application.token.AuthTokens;
import com.hwymin.user.application.token.TokenService;
import com.hwymin.user.domain.entity.RefreshToken;
import com.hwymin.user.domain.entity.User;
import com.hwymin.user.domain.repository.RefreshTokenRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * Refresh rotation: mỗi refresh token chỉ dùng được MỘT lần, dùng xong bị thu hồi và đổi lấy cặp token mới.
 * Một token đã thu hồi mà bị đưa lại nghĩa là nó đã lọt ra ngoài (kẻ trộm hoặc chủ thật đã dùng trước), nên thu hồi
 * luôn mọi phiên của user đó, buộc đăng nhập lại.
 */
@Service
public class RefreshTokenUseCase {

	private final RefreshTokenRepository refreshTokens;
	private final TokenService tokens;

	public RefreshTokenUseCase(RefreshTokenRepository refreshTokens, TokenService tokens) {
		this.refreshTokens = refreshTokens;
		this.tokens = tokens;
	}

	/** noRollbackFor: phải commit việc thu hồi (phát hiện dùng lại, tài khoản bị khoá) dù vẫn trả lỗi cho client. */
	@Transactional(noRollbackFor = { InvalidRefreshTokenException.class, AccountDisabledException.class })
	public AuthTokens refresh(String refreshToken) {
		RefreshToken current = refreshTokens.findByTokenHash(TokenService.hash(refreshToken))
			.orElseThrow(InvalidRefreshTokenException::new);
		Instant now = Instant.now();
		User user = current.getUser();
		if (current.isRevoked()) {
			refreshTokens.revokeAllActive(user.getId(), now);
			throw new InvalidRefreshTokenException();
		}
		if (current.isExpired(now)) {
			throw new InvalidRefreshTokenException();
		}
		current.revoke(now);
		if (!user.isActive()) {
			throw new AccountDisabledException();
		}
		return tokens.issue(user, current.getDeviceId());
	}
}
