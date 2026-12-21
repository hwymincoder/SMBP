package com.hwymin.user.config;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.jwk.RSAKey;

import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.interfaces.RSAPrivateCrtKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.RSAPublicKeySpec;
import java.util.Base64;

/**
 * Đọc khoá ký JWT từ PEM. Chỉ dùng JDK (không cần BouncyCastle).
 */
final class JwtSigningKeys {

	static final int MIN_KEY_BITS = 2048;

	private JwtSigningKeys() {
	}

	/**
	 * Khoá RSA private dạng PEM PKCS#8 ({@code -----BEGIN PRIVATE KEY-----}). Public key suy ra từ private key, kid là (gitleaks:allow, chỉ là tên định dạng)
	 * thumbprint của public key (RFC 7638): cùng khoá thì cùng kid trên mọi instance, đổi khoá thì kid tự đổi.
	 */
	static RSAKey fromPkcs8Pem(String pem) {
		if (pem.contains("BEGIN RSA PRIVATE KEY")) {
			throw new IllegalStateException("jwt.signing-key-pem phải là PEM PKCS#8 (BEGIN PRIVATE KEY), không phải PKCS#1 "
					+ "(BEGIN RSA PRIVATE KEY). Chuyển đổi: openssl pkcs8 -topk8 -nocrypt -in key.pem");
		}
		try {
			String base64 = pem.replaceAll("-----(BEGIN|END) PRIVATE KEY-----", "").replaceAll("\\s", "");
			KeyFactory rsa = KeyFactory.getInstance("RSA");
			RSAPrivateCrtKey privateKey = (RSAPrivateCrtKey) rsa
					.generatePrivate(new PKCS8EncodedKeySpec(Base64.getDecoder().decode(base64)));
			if (privateKey.getModulus().bitLength() < MIN_KEY_BITS) {
				throw new IllegalStateException("Khoá ký JWT phải dài ít nhất " + MIN_KEY_BITS + " bit");
			}
			RSAPublicKey publicKey = (RSAPublicKey) rsa
					.generatePublic(new RSAPublicKeySpec(privateKey.getModulus(), privateKey.getPublicExponent()));
			return new RSAKey.Builder(publicKey).privateKey(privateKey).keyIDFromThumbprint().build();
		}
		catch (GeneralSecurityException | JOSEException | IllegalArgumentException | ClassCastException ex) {
			throw new IllegalStateException("jwt.signing-key-pem không phải khoá RSA PKCS#8 hợp lệ", ex);
		}
	}
}
