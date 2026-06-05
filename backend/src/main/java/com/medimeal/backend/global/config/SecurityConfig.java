package com.medimeal.backend.global.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

	@Bean
	public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
		http
			// REST API + SPA(fetch/axios)이므로 CSRF 토큰을 사용하지 않음
			.csrf(csrf -> csrf.disable())
			// 1단계(골격): 기존 흐름이 깨지지 않도록 모든 요청 허용.
			// 엔드포인트별 접근 제어는 다음 단계에서 단계적으로 강화한다.
			.authorizeHttpRequests(auth -> auth
				.anyRequest().permitAll()
			)
			// 자체 /api/auth/login 을 사용하므로 기본 폼 로그인/HTTP Basic 비활성화
			.formLogin(form -> form.disable())
			.httpBasic(basic -> basic.disable())
			// 세션 기반 인증: 필요 시 세션 생성
			.sessionManagement(session -> session
				.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED)
			)
			// 로그아웃 시 세션 무효화 및 쿠키 제거
			.logout(logout -> logout
				.logoutUrl("/api/auth/logout")
				.logoutSuccessHandler((request, response, authentication) -> response.setStatus(200))
				.invalidateHttpSession(true)
				.deleteCookies("JSESSIONID")
			);

		return http.build();
	}

	@Bean
	public PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}
}
