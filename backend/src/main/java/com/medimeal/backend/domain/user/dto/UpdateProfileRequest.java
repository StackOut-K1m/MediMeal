package com.medimeal.backend.domain.user.dto;

public record UpdateProfileRequest(
	Long userId,
	String name,
	String nickname,
	String phone,
	String birthDate,
	String gender,
	Double height,
	Double weight,
	String activityLevel,
	String healthGoal,
	String allergy,
	String contactEmail
) {}
