package com.medimeal.backend.domain.auth.service;

import java.util.Map;
import java.util.LinkedHashMap;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.medimeal.backend.domain.auth.dto.LoginRequest;
import com.medimeal.backend.domain.auth.dto.PendingLocalSignup;
import com.medimeal.backend.domain.auth.dto.SignupRequest;
import com.medimeal.backend.domain.user.dao.UserDao;
import com.medimeal.backend.domain.user.dao.UserProfilesDao;
import com.medimeal.backend.domain.user.dto.UserInsert;

@Service
public class AuthService {

	private final UserDao userDao;
	private final UserProfilesDao userProfilesDao;
	private final PendingLocalSignupService pendingLocalSignupService;
	private final EmailVerificationService emailVerificationService;
	private final PasswordResetTokenService passwordResetTokenService;
	private final PasswordResetEmailService passwordResetEmailService;
	private final PasswordEncoder passwordEncoder;

	@Value("${frontend.login-uri}")
	private String frontendLoginUri;

	public AuthService(UserDao userDao, UserProfilesDao userProfilesDao,
			PendingLocalSignupService pendingLocalSignupService, EmailVerificationService emailVerificationService,
			PasswordResetTokenService passwordResetTokenService, PasswordResetEmailService passwordResetEmailService,
			PasswordEncoder passwordEncoder) {
		this.userDao = userDao;
		this.userProfilesDao = userProfilesDao;
		this.pendingLocalSignupService = pendingLocalSignupService;
		this.emailVerificationService = emailVerificationService;
		this.passwordResetTokenService = passwordResetTokenService;
		this.passwordResetEmailService = passwordResetEmailService;
		this.passwordEncoder = passwordEncoder;
	}

	public Map<String, String> signup(SignupRequest request) {
		if (userDao.existsByEmail(request.getEmail())) {
			return Map.of("message", "이미 가입된 이메일입니다.");
		}

		String token = pendingLocalSignupService
				.save(new PendingLocalSignup(request.getName(), request.getEmail(), request.getPassword()));
		emailVerificationService.sendVerificationEmail(request.getEmail(), token);
		return Map.of("message", "인증 메일을 발송했습니다. 메일함을 확인해 주세요.");
	}

	public String verifyEmail(String token) {
		PendingLocalSignup pending = pendingLocalSignupService.remove(token);
		if (pending == null) {
			return frontendLoginUri + "?verified=expired";
		}
		if (userDao.existsByEmail(pending.getEmail())) {
			return frontendLoginUri + "?verified=duplicate";
		}

		UserInsert newUser = new UserInsert();
		newUser.setName(pending.getName());
		newUser.setEmail(pending.getEmail());
		newUser.setPassword(passwordEncoder.encode(pending.getPassword()));
		userDao.insertLocalUser(newUser);

		userProfilesDao.initContactEmail(newUser.getId(), pending.getEmail());
		return frontendLoginUri + "?verified=success";
	}

	public Map<String, String> requestPasswordReset(String name, String email) {
		if (userDao.existsByEmailAndNameLocal(name, email)) {
			String token = passwordResetTokenService.createToken(email);
			passwordResetEmailService.sendResetEmail(email, token);
		}
		return Map.of("message", "이메일로 비밀번호 재설정 링크를 발송했습니다. 메일함을 확인해 주세요.");
	}

	public Map<String, String> resetPassword(String token, String newPassword) {
		String email = passwordResetTokenService.validateAndConsume(token);
		if (email == null) {
			return Map.of("success", "false", "message", "링크가 만료되었거나 유효하지 않습니다. 비밀번호 찾기를 다시 시도해 주세요.");
		}
		userDao.updatePasswordByEmail(email, passwordEncoder.encode(newPassword));
		return Map.of("success", "true", "message", "비밀번호가 재설정되었습니다.");
	}

	// 계정 수정 진입 게이트용 — 현재 비밀번호가 맞는지만 확인(변경하지 않음).
	public boolean verifyPassword(Long userId, String password) {
		if (userId == null || password == null || password.isBlank()) {
			return false;
		}
		String email = userDao.findEmailById(userId);
		String storedPassword = userDao.findPasswordById(userId);
		if (email == null || storedPassword == null) {
			return false;
		}
		return passwordMatches(password, storedPassword, email);
	}

	public Map<String, String> changePassword(Long userId, String currentPassword, String newPassword) {
		if (userId == null) {
			throw new IllegalArgumentException("사용자 정보를 확인한 뒤 다시 시도해 주세요.");
		}
		if (currentPassword == null || currentPassword.isBlank()) {
			throw new IllegalArgumentException("현재 비밀번호를 입력해 주세요.");
		}
		if (newPassword == null || newPassword.isBlank()) {
			throw new IllegalArgumentException("새 비밀번호를 입력해 주세요.");
		}
		if (newPassword.length() < 8) {
			throw new IllegalArgumentException("비밀번호는 8자 이상 입력해 주세요.");
		}

		String email = userDao.findEmailById(userId);
		String storedPassword = userDao.findPasswordById(userId);
		if (email == null || storedPassword == null) {
			throw new IllegalArgumentException("로컬 계정만 비밀번호를 변경할 수 있습니다.");
		}
		if (!passwordMatches(currentPassword, storedPassword, email)) {
			throw new IllegalArgumentException("현재 비밀번호가 일치하지 않습니다.");
		}
		if (passwordMatches(newPassword, storedPassword, email)) {
			throw new IllegalArgumentException("새 비밀번호를 기존 비밀번호와 다르게 입력해 주세요.");
		}

		userDao.updatePasswordByEmail(email, passwordEncoder.encode(newPassword));
		return Map.of("success", "true", "message", "비밀번호가 변경되었습니다.");
	}

	public Map<String, String> login(LoginRequest request) {
		String storedPassword = userDao.findPasswordByEmail(request.getEmail());
		if (storedPassword == null || !passwordMatches(request.getPassword(), storedPassword, request.getEmail())) {
			return Map.of("authenticated", "false", "message", "가입한 이메일과 비밀번호를 확인해 주세요.");
		}

		String name = userDao.findNameByEmail(request.getEmail());
		Long userId = userDao.findIdByEmail(request.getEmail());
		String role = userDao.findRoleByEmail(request.getEmail());
		Map<String, String> response = new LinkedHashMap<>();
		response.put("authenticated", "true");
		response.put("message", name + "님, 환영합니다.");
		response.put("name", name);
		response.put("email", request.getEmail());
		response.put("provider", "LOCAL");
		response.put("userId", String.valueOf(userId));
		response.put("role", role == null ? "USER" : role);
		response.put("profileImageUrl", userDao.findProfileImageUrlById(userId));
		return response;
	}

	// BCrypt 해시면 인코더로 비교하고, 기존 평문이면 일치 시 BCrypt로 자동 마이그레이션
	private boolean passwordMatches(String rawPassword, String storedPassword, String email) {
		if (storedPassword.startsWith("$2")) {
			return passwordEncoder.matches(rawPassword, storedPassword);
		}

		if (storedPassword.equals(rawPassword)) {
			userDao.updatePasswordByEmail(email, passwordEncoder.encode(rawPassword));
			return true;
		}

		return false;
	}
}
