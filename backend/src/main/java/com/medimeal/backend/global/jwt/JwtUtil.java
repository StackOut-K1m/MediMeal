package com.medimeal.backend.global.jwt;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

/**
 * JWT 생성·검증 유틸. 서버가 정한 비밀키로 서명하므로, 검증만 통과하면 토큰 안의 claim을 신뢰할 수 있다.
 */
@Component
public class JwtUtil {

	private final SecretKey key;
	private final long accessExpMin;
	private final long refreshExpMin;

	public JwtUtil(
		@Value("${medimeal.jwt.secret}") String secret,
		@Value("${medimeal.jwt.access-exp-min}") long accessExpMin,
		@Value("${medimeal.jwt.refresh-exp-min}") long refreshExpMin
	) {
		this.key = Keys.hmacShaKeyFor(secret.getBytes());
		this.accessExpMin = accessExpMin;
		this.refreshExpMin = refreshExpMin;
	}

	// access token: userId/email/name 을 담아 매 요청 인증에 사용 (소셜 계정은 email 이 null 일 수 있음)
	// role 을 지정하지 않으면 일반 사용자(USER)로 발급한다 (소셜 로그인 등 기존 호출 호환).
	public String createAccessToken(Long userId, String email, String name) {
		return createAccessToken(userId, email, name, "USER");
	}

	// role(USER/ADMIN) 까지 담는 access token. 사이트 로그인·토큰 재발급에서 사용한다.
	public String createAccessToken(Long userId, String email, String name, String role) {
		Map<String, Object> claims = new HashMap<>();
		claims.put("userId", userId);
		claims.put("name", name);
		claims.put("role", role != null ? role : "USER");
		if (email != null) {
			claims.put("email", email);
		}
		return create("accessToken", accessExpMin, claims);
	}

	// refresh token: userId 만 담아 access token 재발급에 사용 (email null 인 소셜 계정도 지원)
	public String createRefreshToken(Long userId) {
		return create("refreshToken", refreshExpMin, Map.of("userId", userId));
	}

	private String create(String subject, long expireMin, Map<String, Object> claims) {
		Date expireDate = new Date(System.currentTimeMillis() + 1000L * 60 * expireMin);
		return Jwts.builder()
			.claims(claims)
			.subject(subject)
			.expiration(expireDate)
			.signWith(key)
			.compact();
	}

	/**
	 * 토큰을 검증하고 claim 을 반환한다. 만료/형식오류/서명훼손 시 JwtException 계열 예외가 발생한다.
	 */
	public Claims getClaims(String token) {
		return Jwts.parser()
			.verifyWith(key)
			.build()
			.parseSignedClaims(token)
			.getPayload();
	}
}
