package com.hwymin.user.config;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.UUID;

@Configuration(proxyBeanMethods = false)
class JwtKeyConfig {

	private static final Logger log = LoggerFactory.getLogger(JwtKeyConfig.class);

	/**
	 * Cặp khoá RSA ký access token.
	 * <ul>
	 * <li>Có {@code jwt.signing-key-pem} (biến môi trường {@code JWT_SIGNING_KEY_PEM}, PEM PKCS#8): dùng khoá cố định đó.
	 * Mọi instance cùng một khoá và cùng kid, restart/deploy không làm hỏng access token đang dùng. BẮT BUỘC khi chạy
	 * nhiều instance (Kubernetes: HPA, deploy canary).</li>
	 * <li>Để trống (chạy local, 1 instance): sinh khoá tạm mỗi lần khởi động như trước. Restart thì access token cũ
	 * (sống 15 phút) hết hiệu lực; frontend tự làm mới bằng refresh token.</li>
	 * </ul>
	 */
	@Bean
	RSAKey jwtSigningKey(@Value("${jwt.signing-key-pem:}") String pem) throws JOSEException {
		if (pem.isBlank()) {
			log.warn("jwt.signing-key-pem chưa đặt: dùng khoá ký JWT tạm sinh lúc khởi động, chỉ phù hợp khi chạy 1 instance");
			return new RSAKeyGenerator(2048).keyID(UUID.randomUUID().toString()).generate();
		}
		RSAKey key = JwtSigningKeys.fromPkcs8Pem(pem);
		log.info("Dùng khoá ký JWT cố định, kid={}", key.getKeyID());
		return key;
	}
}
