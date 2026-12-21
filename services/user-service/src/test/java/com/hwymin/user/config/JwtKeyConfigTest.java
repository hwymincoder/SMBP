package com.hwymin.user.config;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.crypto.RSASSAVerifier;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtKeyConfigTest {

	private static String pem;

	@BeforeAll
	static void generatePem() throws Exception {
		pem = pkcs8Pem(rsaKeyPair(2048));
	}

	@Test
	void sameConfiguredKeyGivesSameKidOnEveryInstance() throws Exception {
		// Hai "pod" đọc cùng một PEM: phải ra cùng kid và cùng public key.
		RSAKey podA = new JwtKeyConfig().jwtSigningKey(pem);
		RSAKey podB = new JwtKeyConfig().jwtSigningKey(pem);

		assertThat(podA.getKeyID()).isNotBlank().isEqualTo(podB.getKeyID());
		assertThat(podA.toPublicJWK()).isEqualTo(podB.toPublicJWK());
		assertThat(podA.isPrivate()).isTrue();
	}

	@Test
	void tokenSignedByOneInstanceVerifiesWithJwksOfAnother() throws Exception {
		RSAKey podA = new JwtKeyConfig().jwtSigningKey(pem);
		RSAKey podB = new JwtKeyConfig().jwtSigningKey(pem);

		SignedJWT token = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(podA.getKeyID()).build(),
				new JWTClaimsSet.Builder().subject("user-1").build());
		token.sign(new RSASSASigner(podA));

		// Service khác chỉ thấy JWKS (phần public) do pod B công bố.
		RSAKey published = (RSAKey) new JWKSet(podB.toPublicJWK()).getKeyByKeyId(token.getHeader().getKeyID());
		assertThat(published).isNotNull();
		assertThat(published.isPrivate()).isFalse();
		assertThat(token.verify(new RSASSAVerifier(published))).isTrue();
	}

	@Test
	void blankConfigFallsBackToTemporaryKeyPerStartup() throws Exception {
		RSAKey first = new JwtKeyConfig().jwtSigningKey("");
		RSAKey second = new JwtKeyConfig().jwtSigningKey("  ");

		assertThat(first.isPrivate()).isTrue();
		assertThat(first.getKeyID()).isNotEqualTo(second.getKeyID());
	}

	@Test
	void rejectsPkcs1Pem() {
		assertThatThrownBy(() -> JwtSigningKeys.fromPkcs8Pem("-----BEGIN RSA PRIVATE KEY-----\nAAAA\n-----END RSA PRIVATE KEY-----")) // gitleaks:allow khoá giả "AAAA"
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("PKCS#8");
	}

	@Test
	void rejectsGarbage() {
		assertThatThrownBy(() -> JwtSigningKeys.fromPkcs8Pem("-----BEGIN PRIVATE KEY-----\nnot-a-key\n-----END PRIVATE KEY-----"))
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("không phải khoá RSA PKCS#8 hợp lệ");
	}

	@Test
	void rejectsShortKeys() throws Exception {
		String weak = pkcs8Pem(rsaKeyPair(1024));
		assertThatThrownBy(() -> JwtSigningKeys.fromPkcs8Pem(weak))
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("2048");
	}

	private static KeyPair rsaKeyPair(int bits) throws Exception {
		KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
		generator.initialize(bits);
		return generator.generateKeyPair();
	}

	private static String pkcs8Pem(KeyPair keyPair) {
		String body = Base64.getMimeEncoder(64, "\n".getBytes()).encodeToString(keyPair.getPrivate().getEncoded());
		return "-----BEGIN PRIVATE KEY-----\n" + body + "\n-----END PRIVATE KEY-----\n";
	}
}
