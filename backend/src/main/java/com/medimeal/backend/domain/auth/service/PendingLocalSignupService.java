package com.medimeal.backend.domain.auth.service;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Service;

import com.medimeal.backend.domain.auth.dto.PendingLocalSignup;

@Service
public class PendingLocalSignupService {

	// 이메일 인증 전 정보는 메모리에만 보관하므로 서버 재시작 시 폐기된다.
	private final Map<String, PendingLocalSignup> pending = new ConcurrentHashMap<>();

	public String save(PendingLocalSignup signup) {
		String token = UUID.randomUUID().toString();
		pending.put(token, signup);
		return token;
	}

	public PendingLocalSignup remove(String token) {
		return pending.remove(token);
	}
}
