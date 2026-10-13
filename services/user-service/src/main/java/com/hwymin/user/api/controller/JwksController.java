package com.hwymin.user.api.controller;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Public key để service khác tự kiểm chữ ký access token mà không phải gọi user-service mỗi request (xem docs/AUTH.md).
 * Chỉ xuất phần public: toPublicJWK() bỏ mọi tham số của private key.
 */
@RestController
class JwksController {

	private final Map<String, Object> jwks;

	JwksController(RSAKey jwtSigningKey) {
		this.jwks = new JWKSet(jwtSigningKey.toPublicJWK()).toJSONObject();
	}

	@GetMapping("/.well-known/jwks.json")
	Map<String, Object> jwks() {
		return jwks;
	}
}
