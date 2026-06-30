package com.medimeal.backend.domain.user.dao;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.medimeal.backend.domain.user.dto.NutritionGoalRequest;

@Mapper
public interface UserProfilesDao {

	void initContactEmail(@Param("userId") long userId, @Param("email") String email);

	NutritionGoalRequest findTargets(@Param("userId") Long userId);

	void updateTargets(@Param("userId") Long userId, @Param("calories") Double calories,
			@Param("carbohydrate") Double carbohydrate, @Param("protein") Double protein, @Param("fat") Double fat,
			@Param("sodium") Double sodium);

	void upsert(@Param("userId") Long userId, @Param("nickname") String nickname, @Param("phone") String phone,
			@Param("birthDate") String birthDate, @Param("gender") String gender, @Param("height") Double height,
			@Param("weight") Double weight, @Param("targetWeight") Double targetWeight,
			@Param("activityLevel") String activityLevel, @Param("healthGoal") String healthGoal,
			@Param("allergy") String allergy, @Param("contactEmail") String contactEmail);

	void upsertWeightRecord(@Param("userId") Long userId, @Param("weight") Double weight);
}
