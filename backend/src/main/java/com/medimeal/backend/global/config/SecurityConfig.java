package com.medimeal.backend.global.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.http.HttpMethod;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import com.medimeal.backend.global.security.UserIdAuthorizationFilter;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

	@Bean
	public SecurityFilterChain securityFilterChain(HttpSecurity http, UserIdAuthorizationFilter userIdFilter) throws Exception {
		http
				// REST API + SPA(fetch/axios)이므로 CSRF 토큰을 사용하지 않음
				.csrf(csrf -> csrf.disable())
				.authorizeHttpRequests(auth -> auth
						.requestMatchers("/oauth2/**", "/login/oauth2/**", "/error", "/uploads/**").permitAll()
						.requestMatchers("/api/auth/login", "/api/auth/signup", "/api/auth/verify",
								"/api/auth/forgot-password", "/api/auth/reset-password",
								"/api/auth/social/signup/confirm").permitAll()
						.requestMatchers(HttpMethod.GET, "/api/foods/search", "/api/foods/external/**",
								"/api/foods/*", "/api/medications/search", "/api/medications/*", "/api/posts/**")
						.permitAll()
						.requestMatchers("/api/admin/**").hasRole("ADMIN")
						.anyRequest().authenticated())
				// 자체 /api/auth/login 을 사용하므로 기본 폼 로그인/HTTP Basic 비활성화
				.formLogin(form -> form.disable()).httpBasic(basic -> basic.disable())
				// 세션 기반 인증: 필요 시 세션 생성
				.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED))
				// 로그아웃 시 세션 무효화 및 쿠키 제거
				.logout(logout -> logout.logoutUrl("/api/auth/logout")
						.logoutSuccessHandler((request, response, authentication) -> response.setStatus(200))
						.invalidateHttpSession(true).deleteCookies("JSESSIONID"))
				.addFilterAfter(userIdFilter, UsernamePasswordAuthenticationFilter.class);

		return http.build();
	}

	@Bean
	public PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}
}
