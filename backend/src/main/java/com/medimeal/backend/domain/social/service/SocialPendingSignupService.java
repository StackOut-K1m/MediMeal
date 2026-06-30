package com.medimeal.backend.domain.social.service;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Service;

import com.medimeal.backend.domain.social.dto.SocialUserProfile;

@Service
public class SocialPendingSignupService {

	private static final long MAX_AGE_SECONDS = 900;
	private final Map<String, PendingSignup> pendingSignups = new ConcurrentHashMap<>();

	public String save(String provider, SocialUserProfile profile) {
		String token = UUID.randomUUID().toString();
		pendingSignups.put(token, new PendingSignup(provider, profile, Instant.now()));
		return token;
	}

	public PendingSignup consume(String token) {
		PendingSignup pending = token == null ? null : pendingSignups.remove(token);
		if (pending == null || pending.createdAt().plusSeconds(MAX_AGE_SECONDS).isBefore(Instant.now())) {
			return null;
		}
		return pending;
	}

	public record PendingSignup(String provider, SocialUserProfile profile, Instant createdAt) {
	}
}
