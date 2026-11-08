package com.hwymin.apigateway.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.ServerAuthenticationEntryPoint;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;

@Configuration(proxyBeanMethods = false)
@EnableWebFluxSecurity
class SecurityConfig {

	private static final String ISSUER = "smbp-user-service";
	private static final byte[] UNAUTHORIZED_BODY = "{\"code\":\"UNAUTHORIZED\",\"message\":\"missing or invalid access token\"}"
			.getBytes(StandardCharsets.UTF_8);

	@Bean
	SecurityWebFilterChain securityFilterChain(ServerHttpSecurity http) {
		ServerAuthenticationEntryPoint unauthorized = (exchange, ex) -> {
			exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
			exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);
			DataBuffer body = exchange.getResponse().bufferFactory().wrap(UNAUTHORIZED_BODY);
			return exchange.getResponse().writeWith(Mono.just(body));
		};
		return http.csrf(ServerHttpSecurity.CsrfSpec::disable)
				.httpBasic(ServerHttpSecurity.HttpBasicSpec::disable)
				.formLogin(ServerHttpSecurity.FormLoginSpec::disable)
				.authorizeExchange(auth -> auth
						.pathMatchers(HttpMethod.OPTIONS).permitAll()
						.pathMatchers("/api/v1/auth/**", "/actuator/health/**", "/actuator/info").permitAll()
						.anyExchange().authenticated())
				.oauth2ResourceServer(rs -> rs.jwt(jwt -> {
				}).authenticationEntryPoint(unauthorized))
				.exceptionHandling(e -> e.authenticationEntryPoint(unauthorized))
				.build();
	}

	@Bean
	ReactiveJwtDecoder jwtDecoder(@Value("${gateway.jwk-set-uri}") String jwkSetUri) {
		NimbusReactiveJwtDecoder decoder = NimbusReactiveJwtDecoder.withJwkSetUri(jwkSetUri)
				.jwsAlgorithm(SignatureAlgorithm.RS256)
				.build();
		decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(ISSUER));
		return decoder;
	}
}
