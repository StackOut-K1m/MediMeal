package com.medimeal.backend.domain.auth.service;

import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.medimeal.backend.domain.auth.dto.LoginRequest;
import com.medimeal.backend.domain.auth.dto.PendingLocalSignup;
import com.medimeal.backend.domain.auth.dto.SignupRequest;
import com.medimeal.backend.domain.user.dao.UserDao;

@Service
public class AuthService {

	private final UserDao userDao;
	private final PendingLocalSignupService pendingLocalSignupService;
	private final EmailVerificationService emailVerificationService;
	private final String frontendLoginUri;

	public AuthService(
		UserDao userDao,
		PendingLocalSignupService pendingLocalSignupService,
		EmailVerificationService emailVerificationService,
		@Value("${frontend.login-uri}") String frontendLoginUri
	) {
		this.userDao = userDao;
		this.pendingLocalSignupService = pendingLocalSignupService;
		this.emailVerificationService = emailVerificationService;
		this.frontendLoginUri = frontendLoginUri;
	}

	public Map<String, String> signup(SignupRequest request) {
		if (userDao.existsByEmail(request.email())) {
			return Map.of("message", "이미 가입된 이메일입니다.");
		}

		String token = pendingLocalSignupService.save(
			new PendingLocalSignup(request.name(), request.email(), request.password())
		);
		emailVerificationService.sendVerificationEmail(request.email(), token);
		return Map.of("message", "인증 메일을 발송했습니다. 메일함을 확인해주세요.");
	}

	public String verifyEmail(String token) {
		PendingLocalSignup pending = pendingLocalSignupService.remove(token);
		if (pending == null) {
			return frontendLoginUri + "?verified=expired";
		}
		if (userDao.existsByEmail(pending.email())) {
			return frontendLoginUri + "?verified=duplicate";
		}
		userDao.insertLocalUser(pending.name(), pending.email(), pending.password());
		return frontendLoginUri + "?verified=success";
	}

	public Map<String, String> login(LoginRequest request) {
		if (!userDao.existsByEmailAndPassword(request.email(), request.password())) {
			return Map.of(
				"authenticated", "false",
				"message", "가입한 이메일과 비밀번호를 확인해주세요."
			);
		}

		String name = userDao.findNameByEmail(request.email());
		Long userId = userDao.findIdByEmail(request.email());
		return Map.of(
			"authenticated", "true",
			"message", name + "님, 환영합니다.",
			"name", name,
			"email", request.email(),
			"provider", "LOCAL",
			"userId", String.valueOf(userId)
		);
	}
}
