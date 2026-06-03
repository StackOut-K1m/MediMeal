package com.medimeal.backend.domain.auth.service;

import java.util.Map;

import org.springframework.stereotype.Service;

import com.medimeal.backend.domain.user.dao.UserDao;
import com.medimeal.backend.domain.auth.dto.LoginRequest;
import com.medimeal.backend.domain.auth.dto.SignupRequest;

@Service
public class AuthService {

	private final UserDao userDao;

	public AuthService(UserDao userDao) {
		this.userDao = userDao;
	}

	public Map<String, String> signup(SignupRequest request) {
		if (userDao.existsByEmail(request.email())) {
			return Map.of("message", "이미 가입된 이메일입니다.");
		}

		userDao.insertLocalUser(request.name(), request.email(), request.password());
		return Map.of("message", "회원가입이 완료되었습니다.");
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
