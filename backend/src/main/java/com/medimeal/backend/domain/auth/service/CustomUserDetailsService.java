package com.medimeal.backend.domain.auth.service;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import com.medimeal.backend.domain.user.dao.UserDao;

@Service
public class CustomUserDetailsService implements UserDetailsService {

	private final UserDao userDao;

	public CustomUserDetailsService(UserDao userDao) {
		this.userDao = userDao;
	}

	@Override
	public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
		if (!userDao.existsByEmail(email)) {
			throw new UsernameNotFoundException("가입되지 않은 이메일입니다: " + email);
		}

		String password = userDao.findPasswordByEmail(email);

		// 소셜 계정은 비밀번호가 없으므로 매칭되지 않는 빈 값을 사용
		return User.withUsername(email)
			.password(password != null ? password : "")
			.authorities("ROLE_USER")
			.build();
	}
}
