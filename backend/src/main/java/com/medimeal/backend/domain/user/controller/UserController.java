package com.medimeal.backend.domain.user.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.medimeal.backend.domain.user.dto.UpdateProfileRequest;
import com.medimeal.backend.domain.user.dto.UserProfileResponse;
import com.medimeal.backend.domain.user.service.UserService;

@RestController
@RequestMapping("/api/user")
public class UserController {

	private final UserService userService;

	public UserController(UserService userService) {
		this.userService = userService;
	}

	// 클라이언트가 보낸 값이 아니라, 검증된 JWT 토큰에서 추출한 userId(principal)로 본인을 식별한다.
	@GetMapping("/me")
	public UserProfileResponse getProfile(@AuthenticationPrincipal Long userId) {
		return userService.getProfileById(userId);
	}

	@PutMapping("/me")
	public UserProfileResponse updateProfile(@AuthenticationPrincipal Long userId,
		@RequestBody UpdateProfileRequest request) {
		// 본문에 어떤 userId가 와도 토큰에서 식별한 본인 userId로 덮어써 위변조를 막는다.
		request.setUserId(userId);
		return userService.updateProfile(request);
	}
}
