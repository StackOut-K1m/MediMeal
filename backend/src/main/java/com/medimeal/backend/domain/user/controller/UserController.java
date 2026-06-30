package com.medimeal.backend.domain.user.controller;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.security.core.Authentication;

import com.medimeal.backend.domain.user.dto.DeleteAccountRequest;
import com.medimeal.backend.domain.user.dto.UpdateProfileRequest;
import com.medimeal.backend.domain.user.dto.UserProfileResponse;
import com.medimeal.backend.domain.user.service.ProfileImageService;
import com.medimeal.backend.domain.user.service.UserService;
import com.medimeal.backend.domain.auth.service.UserAuthorizationService;

@RestController
@RequestMapping("/api/user")
public class UserController {

	private final UserService userService;
	private final ProfileImageService profileImageService;
	private final UserAuthorizationService authorizationService;

	public UserController(UserService userService, ProfileImageService profileImageService,
			UserAuthorizationService authorizationService) {
		this.userService = userService;
		this.profileImageService = profileImageService;
		this.authorizationService = authorizationService;
	}

	@GetMapping("/me")
	public UserProfileResponse getProfile(@RequestParam Long userId, Authentication authentication) {
		authorizationService.requireSameUser(authentication, userId);
		return userService.getProfileById(userId);
	}

	@PutMapping("/me")
	public UserProfileResponse updateProfile(@RequestBody UpdateProfileRequest request, Authentication authentication) {
		authorizationService.requireSameUser(authentication, request.getUserId());
		return userService.updateProfile(request);
	}

	@PutMapping("/me/profile-image")
	public UserProfileResponse updateProfileImage(@RequestParam Long userId,
			@RequestParam("image") MultipartFile image, Authentication authentication) {
		authorizationService.requireSameUser(authentication, userId);
		return profileImageService.upload(userId, image);
	}

	@DeleteMapping("/me/profile-image")
	public UserProfileResponse resetProfileImage(@RequestParam Long userId, Authentication authentication) {
		authorizationService.requireSameUser(authentication, userId);
		return profileImageService.resetToDefault(userId);
	}

	@DeleteMapping("/me")
	public void deleteAccount(@RequestBody DeleteAccountRequest request, Authentication authentication) {
		authorizationService.requireSameUser(authentication, request.userId());
		userService.deleteAccount(request.userId(), request.confirmation());
	}
}
