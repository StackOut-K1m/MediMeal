package com.medimeal.backend.domain.diet.client;

import java.util.Map;

import org.springframework.stereotype.Service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.medimeal.backend.domain.user.dto.UserProfileResponse;
import com.medimeal.backend.domain.user.service.UserService;

@Service
public class UserServiceDietClient implements DietUserClient {

	private final UserService userService;
	private final ObjectMapper objectMapper;

	public UserServiceDietClient(UserService userService, ObjectMapper objectMapper) {
		this.userService = userService;
		this.objectMapper = objectMapper;
	}

	@Override
	public Map<String, Object> getUserProfile(Long userId) {
		UserProfileResponse profile = userService.getProfileById(userId);
		return objectMapper.convertValue(profile, new TypeReference<Map<String, Object>>() {
		});
	}
}
