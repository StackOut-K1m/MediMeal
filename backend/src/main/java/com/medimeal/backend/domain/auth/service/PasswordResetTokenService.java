package com.medimeal.backend.domain.auth.service;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Service;

import com.medimeal.backend.domain.auth.dto.PasswordResetToken;

@Service
public class PasswordResetTokenService {

	// 단일 서버용 임시 저장소다. 재시작 시 사라지며 운영 다중화 시 공유 저장소가 필요하다.
	private final Map<String, PasswordResetToken> tokens = new ConcurrentHashMap<>();

	public String createToken(String email) {
		String token = UUID.randomUUID().toString();
		tokens.put(token, new PasswordResetToken(email, Instant.now().plusSeconds(1800)));
		return token;
	}

	public String validateAndConsume(String token) {
		// remove를 먼저 수행해 정상 토큰도 한 번만 사용할 수 있게 한다.
		PasswordResetToken resetToken = tokens.remove(token);
		if (resetToken == null || resetToken.getExpiresAt().isBefore(Instant.now())) {
			return null;
		}
		return resetToken.getEmail();
	}
}
