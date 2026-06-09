package com.medimeal.backend.domain.auth.service;

import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.medimeal.backend.domain.auth.dto.LoginRequest;
import com.medimeal.backend.domain.auth.dto.PendingLocalSignup;
import com.medimeal.backend.domain.auth.dto.SignupRequest;
import com.medimeal.backend.domain.user.dao.UserDao;
import com.medimeal.backend.domain.user.dao.UserProfilesDao;
import com.medimeal.backend.domain.user.dto.UserInsert;
import com.medimeal.backend.domain.user.dto.UserProfileResponse;
import com.medimeal.backend.global.jwt.JwtUtil;

import io.jsonwebtoken.Claims;

@Service
public class AuthService {

	private final UserDao userDao;
	private final UserProfilesDao userProfilesDao;
	private final PendingLocalSignupService pendingLocalSignupService;
	private final EmailVerificationService emailVerificationService;
	private final PasswordResetTokenService passwordResetTokenService;
	private final PasswordResetEmailService passwordResetEmailService;
	private final PasswordEncoder passwordEncoder;
	private final JwtUtil jwtUtil;

	@Value("${frontend.login-uri}")
	private String frontendLoginUri;

	public AuthService(
		UserDao userDao,
		UserProfilesDao userProfilesDao,
		PendingLocalSignupService pendingLocalSignupService,
		EmailVerificationService emailVerificationService,
		PasswordResetTokenService passwordResetTokenService,
		PasswordResetEmailService passwordResetEmailService,
		PasswordEncoder passwordEncoder,
		JwtUtil jwtUtil
	) {
		this.userDao = userDao;
		this.userProfilesDao = userProfilesDao;
		this.pendingLocalSignupService = pendingLocalSignupService;
		this.emailVerificationService = emailVerificationService;
		this.passwordResetTokenService = passwordResetTokenService;
		this.passwordResetEmailService = passwordResetEmailService;
		this.passwordEncoder = passwordEncoder;
		this.jwtUtil = jwtUtil;
	}

	public Map<String, String> signup(SignupRequest request) {
		if (userDao.existsByEmail(request.getEmail())) {
			return Map.of("message", "이미 가입된 이메일입니다.");
		}

		String token = pendingLocalSignupService.save(
			new PendingLocalSignup(request.getName(), request.getEmail(), request.getPassword())
		);
		emailVerificationService.sendVerificationEmail(request.getEmail(), token);
		return Map.of("message", "인증 메일을 발송했습니다. 메일함을 확인해주세요.");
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
		return Map.of("message", "이메일로 비밀번호 재설정 링크를 발송했습니다. 메일함을 확인해주세요.");
	}

	public Map<String, String> resetPassword(String token, String newPassword) {
		String email = passwordResetTokenService.validateAndConsume(token);
		if (email == null) {
			return Map.of("success", "false", "message", "링크가 만료되었거나 유효하지 않습니다. 비밀번호 찾기를 다시 시도해주세요.");
		}
		userDao.updatePasswordByEmail(email, passwordEncoder.encode(newPassword));
		return Map.of("success", "true", "message", "비밀번호가 재설정되었습니다.");
	}

	public Map<String, String> login(LoginRequest request) {
		String storedPassword = userDao.findPasswordByEmail(request.getEmail());
		if (storedPassword == null || !passwordMatches(request.getPassword(), storedPassword, request.getEmail())) {
			return Map.of(
				"authenticated", "false",
				"message", "가입한 이메일과 비밀번호를 확인해주세요."
			);
		}

		String name = userDao.findNameByEmail(request.getEmail());
		Long userId = userDao.findIdByEmail(request.getEmail());
		String role = userDao.findRoleById(userId);
		if (role == null) {
			role = "USER";
		}

		// JWT 발급: access(인증용) + refresh(재발급용). refresh 는 DB에 저장해 서버가 통제(로그아웃·강제만료)한다.
		String accessToken = jwtUtil.createAccessToken(userId, request.getEmail(), name, role);
		String refreshToken = jwtUtil.createRefreshToken(userId);
		userDao.updateRefreshTokenById(userId, refreshToken);

		return Map.of(
			"authenticated", "true",
			"message", name + "님, 환영합니다.",
			"name", name,
			"email", request.getEmail(),
			"provider", "LOCAL",
			"userId", String.valueOf(userId),
			"accessToken", accessToken,
			"refreshToken", refreshToken,
			"role", role
		);
	}

	// refresh token 으로 access token 을 재발급한다. DB의 refresh 와 일치할 때만 허용하고, refresh 도 새로 교체(rotation)한다.
	public Map<String, String> refresh(String refreshToken) {
		if (refreshToken == null || refreshToken.isBlank()) {
			return Map.of("success", "false", "message", "리프레시 토큰이 필요합니다.");
		}
		try {
			Claims claims = jwtUtil.getClaims(refreshToken);
			Long userId = claims.get("userId", Number.class).longValue();

			String stored = userDao.findRefreshTokenById(userId);
			if (stored == null || !stored.equals(refreshToken)) {
				return Map.of("success", "false", "message", "유효하지 않은 리프레시 토큰입니다.");
			}

			UserProfileResponse profile = userDao.findProfileById(userId);
			String role = userDao.findRoleById(userId);
			if (role == null) {
				role = "USER";
			}
			String newAccessToken = jwtUtil.createAccessToken(userId, profile.getEmail(), profile.getName(), role);
			String newRefreshToken = jwtUtil.createRefreshToken(userId);
			userDao.updateRefreshTokenById(userId, newRefreshToken);

			return Map.of(
				"success", "true",
				"accessToken", newAccessToken,
				"refreshToken", newRefreshToken
			);
		} catch (Exception e) {
			return Map.of("success", "false", "message", "유효하지 않은 리프레시 토큰입니다.");
		}
	}

	// 로그아웃: DB의 refresh token 을 제거해 더 이상 재발급되지 않도록 한다.
	public Map<String, String> logout(String refreshToken) {
		if (refreshToken != null && !refreshToken.isBlank()) {
			try {
				Claims claims = jwtUtil.getClaims(refreshToken);
				Long userId = claims.get("userId", Number.class).longValue();
				userDao.updateRefreshTokenById(userId, null);
			} catch (Exception ignored) {
				// 토큰이 이미 만료/무효여도 로그아웃은 성공으로 처리
			}
		}
		return Map.of("success", "true", "message", "로그아웃 되었습니다.");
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
