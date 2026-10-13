package com.hwymin.user.api.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;

/** Kiểm tra đầu vào từ client dùng chung cho các controller: sai thì 400 trước khi chạm tới use case. */
final class RequestValidator {

	private static final Pattern EMAIL = Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)+$");
	private static final Pattern OTP = Pattern.compile("\\d{6}");
	static final int MIN_PASSWORD_LENGTH = 8;
	/** BCrypt chỉ dùng 72 byte đầu, và Spring Security 7 từ chối mật khẩu dài hơn: chặn ở đây thành 400. */
	static final int MAX_PASSWORD_BYTES = 72;
	static final int MAX_NAME_LENGTH = 255;
	static final int MAX_BIO_LENGTH = 500;
	static final int MAX_URL_LENGTH = 500;

	private RequestValidator() {
	}

	static void requireEmail(String email) {
		if (email == null || email.length() > 255 || !EMAIL.matcher(email.trim()).matches()) {
			throw badRequest("email is invalid");
		}
	}

	static void requirePassword(String password) {
		if (password == null || password.length() < MIN_PASSWORD_LENGTH
				|| password.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
			throw badRequest("password must be at least " + MIN_PASSWORD_LENGTH + " characters and at most "
					+ MAX_PASSWORD_BYTES + " bytes");
		}
	}

	static void requireOtp(String otp) {
		if (otp == null || !OTP.matcher(otp).matches()) {
			throw badRequest("otp must be 6 digits");
		}
	}

	static void requireNotBlank(String value, String field) {
		if (value == null || value.isBlank()) {
			throw badRequest(field + " is required");
		}
	}

	/** null được phép (= không đổi); có giá trị thì không được rỗng và không quá dài. */
	static void optionalDisplayName(String displayName) {
		if (displayName != null && (displayName.isBlank() || displayName.length() > MAX_NAME_LENGTH)) {
			throw badRequest("displayName must be 1-" + MAX_NAME_LENGTH + " characters");
		}
	}

	static void optionalBio(String bio) {
		if (bio != null && bio.length() > MAX_BIO_LENGTH) {
			throw badRequest("bio must be at most " + MAX_BIO_LENGTH + " characters");
		}
	}

	/** Rỗng = xoá avatar; có giá trị thì phải là URL http(s) tuyệt đối. */
	static void optionalAvatarUrl(String url) {
		if (url == null || url.isEmpty()) {
			return;
		}
		if (url.length() > MAX_URL_LENGTH || !isHttpUrl(url)) {
			throw badRequest("avatarUrl must be an http(s) URL of at most " + MAX_URL_LENGTH + " characters");
		}
	}

	/** "Bearer &lt;token&gt;" → token; thiếu header hoặc sai dạng → null (TokenService trả 401). */
	static String bearerToken(String authorization) {
		if (authorization == null || !authorization.regionMatches(true, 0, "Bearer ", 0, 7)) {
			return null;
		}
		return authorization.substring(7).trim();
	}

	static ResponseStatusException badRequest(String message) {
		return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
	}

	private static boolean isHttpUrl(String url) {
		try {
			URI uri = new URI(url);
			return ("http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme()))
					&& uri.getHost() != null;
		}
		catch (Exception ex) {
			return false;
		}
	}
}
