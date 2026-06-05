package com.medimeal.backend.domain.auth.controller;

import java.net.URI;
import java.util.Map;

import org.springframework.http.ResponseEntity;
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
	public Map<String, String> login(@RequestBody LoginRequest request) {
		return authService.login(request);
	}

	@GetMapping("/verify")
	public ResponseEntity<Void> verifyEmail(@RequestParam String token) {
		String location = authService.verifyEmail(token);
		return ResponseEntity.status(302).location(URI.create(location)).build();
	}

	@PostMapping("/forgot-password")
	public Map<String, String> forgotPassword(@RequestBody ForgotPasswordRequest request) {
		return authService.requestPasswordReset(request.name(), request.email());
	}

	@PostMapping("/reset-password")
	public Map<String, String> resetPassword(@RequestBody ResetPasswordRequest request) {
		return authService.resetPassword(request.token(), request.newPassword());
	}
}
