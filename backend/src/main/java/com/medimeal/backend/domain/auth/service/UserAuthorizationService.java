package com.medimeal.backend.domain.auth.service;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.medimeal.backend.domain.auth.dto.AuthenticatedUser;

@Service
public class UserAuthorizationService {

	public Long currentUserId(Authentication authentication) {
		if (authentication != null && authentication.getPrincipal() instanceof AuthenticatedUser user) {
			return user.userId();
		}
		return null;
	}

	public Long requireCurrentUser(Authentication authentication) {
		Long userId = currentUserId(authentication);
		if (userId == null) {
			throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
		}
		return userId;
	}

	public void requireSameUser(Authentication authentication, Long requestedUserId) {
		Long currentUserId = requireCurrentUser(authentication);
		if (requestedUserId == null || !currentUserId.equals(requestedUserId)) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "다른 사용자의 정보에는 접근할 수 없습니다.");
		}
	}
}
