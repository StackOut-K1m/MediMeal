package com.medimeal.backend.domain.auth.service;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Service;

import com.medimeal.backend.domain.auth.dto.PendingLocalSignup;

@Service
public class PendingLocalSignupService {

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
