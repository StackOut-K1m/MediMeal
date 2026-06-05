package com.medimeal.backend.domain.user.dao;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class UserProfilesDao {

	private final JdbcTemplate jdbcTemplate;

	public UserProfilesDao(JdbcTemplate jdbcTemplate) {
		this.jdbcTemplate = jdbcTemplate;
	}

	public void initContactEmail(long userId, String email) {
		jdbcTemplate.update("""
			INSERT INTO user_profiles (id, contact_email)
			VALUES (?, ?)
			ON DUPLICATE KEY UPDATE contact_email = IF(contact_email IS NULL, VALUES(contact_email), contact_email)
			""",
			userId, email
		);
	}

	public void upsert(Long userId, String nickname, String phone, String birthDate,
			String gender, Double height, Double weight,
			String activityLevel, String healthGoal, String allergy, String contactEmail) {
		jdbcTemplate.update("""
			INSERT INTO user_profiles
			  (id, nickname, phone, birth_date, gender, height, weight, activity_level, health_goal, allergy, contact_email)
			VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
			ON DUPLICATE KEY UPDATE
			  nickname      = VALUES(nickname),
			  phone         = VALUES(phone),
			  birth_date    = VALUES(birth_date),
			  gender        = VALUES(gender),
			  height        = VALUES(height),
			  weight        = VALUES(weight),
			  activity_level = VALUES(activity_level),
			  health_goal   = VALUES(health_goal),
			  allergy       = VALUES(allergy),
			  contact_email = VALUES(contact_email)
			""",
			userId, nickname, phone, birthDate,
			gender, height, weight,
			activityLevel, healthGoal, allergy, contactEmail
		);
	}
}
