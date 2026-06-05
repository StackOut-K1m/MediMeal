package com.medimeal.backend.domain.auth.service;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Service;

import com.medimeal.backend.domain.auth.dto.PasswordResetToken;

@Service
public class PasswordResetTokenService {

	private final Map<String, PasswordResetToken> tokens = new ConcurrentHashMap<>();

	public String createToken(String email) {
		String token = UUID.randomUUID().toString();
		tokens.put(token, new PasswordResetToken(email, Instant.now().plusSeconds(1800)));
		return token;
	}

	public String validateAndConsume(String token) {
		PasswordResetToken resetToken = tokens.remove(token);
		if (resetToken == null || resetToken.getExpiresAt().isBefore(Instant.now())) {
			return null;
		}
		return resetToken.getEmail();
	}
}
