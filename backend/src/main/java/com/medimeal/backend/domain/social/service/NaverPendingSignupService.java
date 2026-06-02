package com.medimeal.backend.domain.social.service;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Service;

import com.medimeal.backend.domain.social.dto.SocialUserProfile;

@Service
public class NaverPendingSignupService {

	private final Map<String, SocialUserProfile> pendingSignups = new ConcurrentHashMap<>();

	public String save(SocialUserProfile profile) {
		String token = UUID.randomUUID().toString();
		pendingSignups.put(token, profile);
		return token;
	}

	public SocialUserProfile remove(String token) {
		return pendingSignups.remove(token);
	}
}
