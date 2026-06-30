package com.medimeal.backend.domain.social.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

@Service
public class OAuthAuthorizationRequestService {

	private static final String SESSION_KEY = OAuthAuthorizationRequestService.class.getName() + ".requests";
	private static final long MAX_AGE_SECONDS = 600;
	private final SecureRandom secureRandom = new SecureRandom();

	public OAuthRequest begin(String provider, String requestedFlow, Long linkingUserId, HttpServletRequest request) {
		String flow = switch (requestedFlow == null ? "login" : requestedFlow) {
			case "login", "signup", "link" -> requestedFlow == null ? "login" : requestedFlow;
			default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "지원하지 않는 소셜 로그인 흐름입니다.");
		};
		if ("link".equals(flow) && linkingUserId == null) {
			throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "계정을 연결하려면 로그인해야 합니다.");
		}

		String state = randomToken(32);
		String verifier = randomToken(64);
		OAuthRequest oauthRequest = new OAuthRequest(provider, flow, state, verifier, linkingUserId, Instant.now());
		requests(request.getSession(true)).put(state, oauthRequest);
		return oauthRequest;
	}

	public OAuthRequest consume(String provider, String state, HttpServletRequest request) {
		HttpSession session = request.getSession(false);
		OAuthRequest stored = session == null || state == null ? null : requests(session).remove(state);
		if (stored == null || !provider.equals(stored.provider())
				|| stored.createdAt().plusSeconds(MAX_AGE_SECONDS).isBefore(Instant.now())) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "소셜 로그인 요청이 만료되었거나 올바르지 않습니다.");
		}
		return stored;
	}

	public String codeChallenge(String verifier) {
		try {
			byte[] digest = MessageDigest.getInstance("SHA-256").digest(verifier.getBytes(StandardCharsets.US_ASCII));
			return Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
		} catch (NoSuchAlgorithmException exception) {
			throw new IllegalStateException("SHA-256 is not available.", exception);
		}
	}

	@SuppressWarnings("unchecked")
	private Map<String, OAuthRequest> requests(HttpSession session) {
		Object value = session.getAttribute(SESSION_KEY);
		if (value instanceof Map<?, ?> map) {
			return (Map<String, OAuthRequest>) map;
		}
		Map<String, OAuthRequest> requests = new HashMap<>();
		session.setAttribute(SESSION_KEY, requests);
		return requests;
	}

	private String randomToken(int bytes) {
		byte[] value = new byte[bytes];
		secureRandom.nextBytes(value);
		return Base64.getUrlEncoder().withoutPadding().encodeToString(value);
	}

	public record OAuthRequest(String provider, String flow, String state, String codeVerifier, Long linkingUserId,
			Instant createdAt) {
	}
}
