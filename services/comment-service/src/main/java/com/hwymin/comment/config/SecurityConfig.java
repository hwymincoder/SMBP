package com.hwymin.comment.config;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Kiểm access token do user-service cấp, ngay tại service này (docs/AUTH.md): khoá công khai lấy từ JWKS và được cache,
 * nên không gọi user-service mỗi request. Chỉ nhận RS256, đúng issuer, còn hạn; userId = claim sub.
 */
@Configuration(proxyBeanMethods = false)
class SecurityConfig {

	/** Khớp TokenService.ISSUER của user-service. */
	static final String ISSUER = "smbp-user-service";

	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
		AuthenticationEntryPoint unauthorized = (request, response, ex) -> {
			response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
			response.setContentType(MediaType.APPLICATION_JSON_VALUE);
			response.setCharacterEncoding("UTF-8");
			response.getWriter().write("{\"code\":\"UNAUTHORIZED\",\"message\":\"missing or invalid access token\"}");
		};
		http.csrf(csrf -> csrf.disable())
				.sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.authorizeHttpRequests(auth -> auth
						.requestMatchers("/actuator/health/**", "/actuator/info", "/actuator/prometheus", "/internal/**").permitAll()
						.anyRequest().authenticated())
				.oauth2ResourceServer(rs -> rs.jwt(jwt -> {
				}).authenticationEntryPoint(unauthorized))
				.exceptionHandling(e -> e.authenticationEntryPoint(unauthorized));
		return http.build();
	}

	/**
	 * Tự tạo decoder thay vì để Spring Boot tạo: bản tự động chỉ kiểm issuer khi có issuer-uri, mà issuer-uri lại bắt
	 * buộc user-service có endpoint OIDC discovery (không có). Decoder tải JWKS lúc kiểm token đầu tiên, nên service
	 * khởi động được cả khi user-service chưa chạy.
	 */
	@Bean
	JwtDecoder jwtDecoder(@Value("${spring.security.oauth2.resourceserver.jwt.jwk-set-uri}") String jwkSetUri) {
		NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(jwkSetUri)
				.jwsAlgorithm(SignatureAlgorithm.RS256)
				.build();
		decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(ISSUER));
		return decoder;
	}
}
