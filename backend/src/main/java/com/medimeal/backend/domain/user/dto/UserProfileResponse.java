package com.medimeal.backend.domain.user.dto;

public record UserProfileResponse(
	Long id,
	String name,
	String nickname,
	String email,
	String phone,
	String profileImageUrl,
	String birthDate,
	String gender,
	Double height,
	Double weight,
	String activityLevel,
	String healthGoal,
	String allergy,
	String contactEmail,
	String provider
) {}
