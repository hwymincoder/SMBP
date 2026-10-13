package com.hwymin.user.config;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.UUID;

@Configuration(proxyBeanMethods = false)
class JwtKeyConfig {

	/**
	 * Cặp khoá RSA ký access token. kid ngẫu nhiên để service khác biết khoá đổi thì tải lại JWKS.
	 * shortcut: sinh mới mỗi lần khởi động, nên restart thì access token cũ (sống 15 phút) hết hiệu lực, và chạy
	 * nhiều instance thì mỗi instance một khoá. Khi chạy nhiều instance: nạp khoá cố định từ secret/config.
	 */
	@Bean
	RSAKey jwtSigningKey() throws JOSEException {
		return new RSAKeyGenerator(2048).keyID(UUID.randomUUID().toString()).generate();
	}
}
