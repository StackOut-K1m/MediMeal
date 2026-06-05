package com.medimeal.backend.domain.user.dao;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface UserProfilesDao {

	void initContactEmail(@Param("userId") long userId, @Param("email") String email);

	void upsert(@Param("userId") Long userId, @Param("nickname") String nickname,
		@Param("phone") String phone, @Param("birthDate") String birthDate,
		@Param("gender") String gender, @Param("height") Double height, @Param("weight") Double weight,
		@Param("activityLevel") String activityLevel, @Param("healthGoal") String healthGoal,
		@Param("allergy") String allergy, @Param("contactEmail") String contactEmail);
}
