package com.medimeal.backend.global.jwt;

import java.io.IOException;
import java.util.List;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 모든 요청에서 Authorization 헤더의 Bearer 토큰을 검증해 인증 정보를 SecurityContext 에 저장한다.
 * 토큰이 없거나 유효하지 않으면 인증 없이 통과한다(보호된 엔드포인트는 추후 단계에서 차단).
 */
@Component
public class JwtVerificationFilter extends OncePerRequestFilter {

	private final JwtUtil jwtUtil;

	public JwtVerificationFilter(JwtUtil jwtUtil) {
		this.jwtUtil = jwtUtil;
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
		FilterChain filterChain) throws ServletException, IOException {

		String token = extractToken(request);
		if (token != null) {
			try {
				Claims claims = jwtUtil.getClaims(token);
				Long userId = claims.get("userId", Number.class).longValue();
				// 토큰에 담긴 role 로 권한을 부여한다. role claim 이 없으면 일반 사용자로 간주.
				String role = claims.get("role", String.class);
				String authority = "ROLE_" + (role != null ? role : "USER");

				UsernamePasswordAuthenticationToken authentication =
					new UsernamePasswordAuthenticationToken(
						userId, null, List.of(new SimpleGrantedAuthority(authority)));
				SecurityContextHolder.getContext().setAuthentication(authentication);
			} catch (Exception e) {
				// 만료/형식오류/서명훼손 등: 인증하지 않고 통과한다.
				SecurityContextHolder.clearContext();
			}
		}

		filterChain.doFilter(request, response);
	}

	// Authorization 헤더가 'Bearer '로 시작하면 토큰 부분만 추출
	private String extractToken(HttpServletRequest request) {
		String header = request.getHeader("Authorization");
		if (header != null && header.startsWith("Bearer ")) {
			return header.substring(7);
		}
		return null;
	}
}
