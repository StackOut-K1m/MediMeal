package com.medimeal.backend.domain.auth.controller;

import java.net.URI;
import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.medimeal.backend.domain.auth.dto.ForgotPasswordRequest;
import com.medimeal.backend.domain.auth.dto.LoginRequest;
import com.medimeal.backend.domain.auth.dto.ResetPasswordRequest;
import com.medimeal.backend.domain.auth.dto.SignupRequest;
import com.medimeal.backend.domain.auth.service.AuthService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

@RestController
@RequestMapping("/api/auth")
public class AuthRestController {

	private final AuthService authService;

	public AuthRestController(AuthService authService) {
		this.authService = authService;
	}

	@PostMapping("/signup")
	public Map<String, String> signup(@RequestBody SignupRequest request) {
		return authService.signup(request);
	}

	@PostMapping("/login")
	public Map<String, String> login(@RequestBody LoginRequest request, HttpServletRequest httpRequest) {
		Map<String, String> result = authService.login(request);
		if ("true".equals(result.get("authenticated"))) {
			establishSession(request.getEmail(), httpRequest);
		}
		return result;
	}

	@GetMapping("/verify")
	public ResponseEntity<Void> verifyEmail(@RequestParam String token) {
		String location = authService.verifyEmail(token);
		return ResponseEntity.status(302).location(URI.create(location)).build();
	}

	@PostMapping("/forgot-password")
	public Map<String, String> forgotPassword(@RequestBody ForgotPasswordRequest request) {
		return authService.requestPasswordReset(request.getName(), request.getEmail());
	}

	@PostMapping("/reset-password")
	public Map<String, String> resetPassword(@RequestBody ResetPasswordRequest request) {
		return authService.resetPassword(request.getToken(), request.getNewPassword());
	}

	// 로그인 성공 시 SecurityContext를 세션에 저장해 세션 기반 인증 상태를 생성한다.
	private void establishSession(String email, HttpServletRequest httpRequest) {
		UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
			email, null, List.of(new SimpleGrantedAuthority("ROLE_USER"))
		);
		SecurityContext context = SecurityContextHolder.createEmptyContext();
		context.setAuthentication(authentication);
		SecurityContextHolder.setContext(context);

		HttpSession session = httpRequest.getSession(true);
		session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, context);
	}
}
