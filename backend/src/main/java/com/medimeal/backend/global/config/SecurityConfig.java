package com.medimeal.backend.global.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import com.medimeal.backend.global.jwt.JwtVerificationFilter;

import jakarta.servlet.http.HttpServletResponse;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

	private final JwtVerificationFilter jwtVerificationFilter;

	public SecurityConfig(JwtVerificationFilter jwtVerificationFilter) {
		this.jwtVerificationFilter = jwtVerificationFilter;
	}

	@Bean
	public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
		http
			// REST API + SPA(fetch/axios)이므로 CSRF 토큰을 사용하지 않음
			.csrf(csrf -> csrf.disable())
			// /api/user/** 는 유효한 JWT(사이트·소셜 모두 발급) 가 있어야 접근 가능.
			// 나머지(로그인·회원가입·소셜 OAuth·기타 도메인)는 토큰 없이 허용.
			.authorizeHttpRequests(auth -> auth
				.requestMatchers("/api/user/**").authenticated()
				.requestMatchers(HttpMethod.POST, "/api/posts/**").authenticated()
					.requestMatchers(HttpMethod.PUT, "/api/posts/**").authenticated()
					.requestMatchers(HttpMethod.DELETE, "/api/posts/**").authenticated()
					.anyRequest().permitAll()
			)
			// 자체 /api/auth/login 을 사용하므로 기본 폼 로그인/HTTP Basic 비활성화
			.formLogin(form -> form.disable())
			.httpBasic(basic -> basic.disable())
			// JWT 기반 인증: 서버가 세션을 만들지 않는 STATELESS 정책
			.sessionManagement(session -> session
				.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
			)
			// 인증 실패(토큰 없음·만료) 시 401 반환 → 프론트의 refresh 재시도 흐름을 트리거
			.exceptionHandling(ex -> ex.authenticationEntryPoint(
				(request, response, authException) -> response.sendError(HttpServletResponse.SC_UNAUTHORIZED)
			))
			// 모든 요청 전에 JWT 토큰을 검증해 인증 정보를 설정
			.addFilterBefore(jwtVerificationFilter, UsernamePasswordAuthenticationFilter.class);

		return http.build();
	}

	@Bean
	public PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}
}
