package com.medimeal.backend.domain.auth.controller;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.medimeal.backend.domain.auth.dto.ChangePasswordRequest;
import com.medimeal.backend.domain.auth.dto.ForgotPasswordRequest;
import com.medimeal.backend.domain.auth.dto.LoginRequest;
import com.medimeal.backend.domain.auth.dto.ResetPasswordRequest;
import com.medimeal.backend.domain.auth.dto.SignupRequest;
import com.medimeal.backend.domain.auth.service.AuthService;
import com.medimeal.backend.domain.auth.service.SessionAuthenticationService;
import com.medimeal.backend.domain.auth.service.UserAuthorizationService;
import com.medimeal.backend.domain.social.service.SocialAccountService;
import com.medimeal.backend.domain.user.dao.UserDao;
import com.medimeal.backend.domain.user.dto.UserProfileResponse;

import jakarta.servlet.http.HttpServletRequest;

@RestController
@RequestMapping("/api/auth")
public class AuthRestController {

	private final AuthService authService;
	private final SessionAuthenticationService sessionAuthenticationService;
	private final UserAuthorizationService userAuthorizationService;
	private final UserDao userDao;
	private final SocialAccountService socialAccountService;

	public AuthRestController(AuthService authService, SessionAuthenticationService sessionAuthenticationService,
			UserAuthorizationService userAuthorizationService, UserDao userDao,
			SocialAccountService socialAccountService) {
		this.authService = authService;
		this.sessionAuthenticationService = sessionAuthenticationService;
		this.userAuthorizationService = userAuthorizationService;
		this.userDao = userDao;
		this.socialAccountService = socialAccountService;
	}

	@PostMapping("/signup")
	public Map<String, String> signup(@RequestBody SignupRequest request) {
		return authService.signup(request);
	}

	@PostMapping("/login")
	public Map<String, String> login(@RequestBody LoginRequest request, HttpServletRequest httpRequest) {
		Map<String, String> result = authService.login(request);
		if ("true".equals(result.get("authenticated"))) {
			Long userId = Long.valueOf(result.get("userId"));
			sessionAuthenticationService.establishSession(userId, request.getEmail(), result.get("role"), httpRequest);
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

	@PostMapping("/change-password")
	public Map<String, String> changePassword(@RequestBody ChangePasswordRequest request, Authentication authentication) {
		userAuthorizationService.requireSameUser(authentication, request.getUserId());
		return authService.changePassword(request.getUserId(), request.getCurrentPassword(), request.getNewPassword());
	}

	// 계정 수정 진입 게이트: 현재 비밀번호 확인만 수행
	@PostMapping("/verify-password")
	public Map<String, Object> verifyPassword(@RequestBody ChangePasswordRequest request, Authentication authentication) {
		userAuthorizationService.requireSameUser(authentication, request.getUserId());
		boolean valid = authService.verifyPassword(request.getUserId(), request.getCurrentPassword());
		return Map.of("valid", valid);
	}

	@GetMapping("/me")
	public Map<String, Object> session(Authentication authentication) {
		Long userId = userAuthorizationService.requireCurrentUser(authentication);
		UserProfileResponse profile = userDao.findProfileById(userId);
		Map<String, Object> result = new LinkedHashMap<>();
		result.put("authenticated", true);
		result.put("userId", userId);
		result.put("name", profile == null ? "사용자" : profile.getName());
		result.put("email", profile == null ? null : profile.getEmail());
		result.put("provider", profile == null ? "LOCAL" : profile.getProvider());
		result.put("role", userDao.findRoleById(userId));
		result.put("profileImageUrl", profile == null ? null : profile.getProfileImageUrl());
		result.put("linkedProviders", socialAccountService.findProviders(userId));
		return result;
	}
}
