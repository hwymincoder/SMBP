package com.hwymin.configserver;

import org.springframework.beans.factory.InitializingBean;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

@Component
public class EncryptKeyGuard implements InitializingBean {

	static final String PROPERTY = "encrypt.key";

	static final int MIN_LENGTH = 32;

	private static final String HOW_TO_FIX = "Set ENCRYPT_KEY in docker/.env to a random key of at least "
			+ MIN_LENGTH + " characters (generate one with: openssl rand -base64 32). "
			+ "Local services and Docker Compose read this file - see docker/README.md.";

	private final Environment environment;

	public EncryptKeyGuard(Environment environment) {
		this.environment = environment;
	}

	@Override
	public void afterPropertiesSet() {
		String key = Binder.get(environment).bind(PROPERTY, String.class).orElse(null);
		String problem = problemWith(key);
		if (problem != null) {
			throw new IllegalStateException(problem + " " + HOW_TO_FIX);
		}
	}

	static String problemWith(String key) {
		if (key == null || key.isBlank()) {
			return "config-server refuses to start: " + PROPERTY + " is not set or is blank.";
		}
		if (key.startsWith("${")) {
			return "config-server refuses to start: " + PROPERTY
					+ " is an unresolved placeholder (ENCRYPT_KEY is not configured).";
		}
		if (key.length() < MIN_LENGTH) {
			return "config-server refuses to start: " + PROPERTY + " is shorter than " + MIN_LENGTH + " characters.";
		}
		return null;
	}
}
