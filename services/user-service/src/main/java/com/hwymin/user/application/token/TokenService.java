package com.hwymin.user.application.token;

import com.hwymin.user.application.exception.InvalidAccessTokenException;
import com.hwymin.user.domain.entity.RefreshToken;
import com.hwymin.user.domain.entity.User;
import com.hwymin.user.domain.repository.RefreshTokenRepository;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JOSEObjectType;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.JWSSigner;
import com.nimbusds.jose.JWSVerifier;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.crypto.RSASSAVerifier;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.text.ParseException;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.HexFormat;
import java.util.UUID;

/**
 * Cấp và kiểm token. Hợp đồng access token (service khác dựa vào, xem docs/AUTH.md): JWT RS256, header có kid,
 * claim iss = {@link #ISSUER}, sub = userId, user_type, exp sau {@link #ACCESS_TOKEN_TTL}.
 * Refresh token là chuỗi ngẫu nhiên không mang thông tin; DB chỉ lưu SHA-256 của nó.
 */
@Service
public class TokenService {

	public static final String ISSUER = "smbp-user-service";
	static final Duration ACCESS_TOKEN_TTL = Duration.ofMinutes(15);
	static final Duration REFRESH_TOKEN_TTL = Duration.ofDays(30);

	private static final SecureRandom RANDOM = new SecureRandom();

	private final RSAKey key;
	private final JWSSigner signer;
	private final JWSVerifier verifier;
	private final RefreshTokenRepository refreshTokens;

	public TokenService(RSAKey jwtSigningKey, RefreshTokenRepository refreshTokens) {
		try {
			this.key = jwtSigningKey;
			this.signer = new RSASSASigner(jwtSigningKey);
			this.verifier = new RSASSAVerifier(jwtSigningKey.toRSAPublicKey());
		}
		catch (JOSEException ex) {
			throw new IllegalStateException("invalid JWT signing key", ex);
		}
		this.refreshTokens = refreshTokens;
	}

	/** Lưu một refresh token mới cho user (tham gia transaction của bên gọi) và ký access token đi kèm. */
	public AuthTokens issue(User user, String deviceId) {
		byte[] random = new byte[32];
		RANDOM.nextBytes(random);
		String refreshToken = Base64.getUrlEncoder().withoutPadding().encodeToString(random);
		Instant now = Instant.now();
		refreshTokens.save(new RefreshToken(user, hash(refreshToken), deviceId, now.plus(REFRESH_TOKEN_TTL)));
		return new AuthTokens(accessToken(user, now), ACCESS_TOKEN_TTL, refreshToken);
	}

	/** @return userId (claim sub) của access token hợp lệ; mọi lỗi (null, sai định dạng/chữ ký/issuer, hết hạn) → 401 */
	public UUID verifyAccessToken(String token) {
		if (token == null) {
			throw new InvalidAccessTokenException();
		}
		try {
			SignedJWT jwt = SignedJWT.parse(token);
			// Chỉ nhận đúng thuật toán mình ký: chặn kiểu tấn công đổi alg (none, HS256 dùng public key làm secret).
			if (!JWSAlgorithm.RS256.equals(jwt.getHeader().getAlgorithm()) || !jwt.verify(verifier)) {
				throw new InvalidAccessTokenException();
			}
			JWTClaimsSet claims = jwt.getJWTClaimsSet();
			Date expiresAt = claims.getExpirationTime();
			if (!ISSUER.equals(claims.getIssuer()) || expiresAt == null || !expiresAt.toInstant().isAfter(Instant.now())) {
				throw new InvalidAccessTokenException();
			}
			return UUID.fromString(claims.getSubject());
		}
		catch (ParseException | JOSEException | IllegalArgumentException | NullPointerException ex) {
			throw new InvalidAccessTokenException();
		}
	}

	public static String hash(String refreshToken) {
		try {
			return HexFormat.of().formatHex(
					MessageDigest.getInstance("SHA-256").digest(refreshToken.getBytes(StandardCharsets.UTF_8)));
		}
		catch (NoSuchAlgorithmException ex) {
			throw new IllegalStateException("SHA-256 is always available on the JVM", ex);
		}
	}

	private String accessToken(User user, Instant now) {
		JWTClaimsSet claims = new JWTClaimsSet.Builder()
			.issuer(ISSUER)
			.subject(user.getId().toString())
			.claim("user_type", user.getUserType().name())
			.issueTime(Date.from(now))
			.expirationTime(Date.from(now.plus(ACCESS_TOKEN_TTL)))
			.jwtID(UUID.randomUUID().toString())
			.build();
		SignedJWT jwt = new SignedJWT(
				new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(key.getKeyID()).type(JOSEObjectType.JWT).build(), claims);
		try {
			jwt.sign(signer);
		}
		catch (JOSEException ex) {
			throw new IllegalStateException("cannot sign access token", ex);
		}
		return jwt.serialize();
	}
}
