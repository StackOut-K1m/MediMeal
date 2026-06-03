package com.medimeal.backend.domain.user.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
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

	@GetMapping("/me")
	public UserProfileResponse getProfile(@RequestParam Long userId) {
		return userService.getProfileById(userId);
	}

	@PutMapping("/me")
	public UserProfileResponse updateProfile(@RequestBody UpdateProfileRequest request) {
		return userService.updateProfile(request);
	}
}
