package com.medimeal.backend.domain.user.dao;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import com.medimeal.backend.domain.user.dto.UserProfileResponse;

@Repository
public class UserDao {

	// JdbcTemplate은 Spring에서 DB에 SQL을 쉽게 보내게 해주는 도구
	private final JdbcTemplate jdbcTemplate;

	public UserDao(JdbcTemplate jdbcTemplate) {
		this.jdbcTemplate = jdbcTemplate;
	}

	public boolean existsByEmail(String email) {
		Integer count = jdbcTemplate.queryForObject(
			"SELECT COUNT(*) FROM users WHERE email = ?",
			Integer.class,
			email
		);
		return count != null && count > 0;
	}

	public long insertLocalUser(String name, String email, String password) {
		KeyHolder keyHolder = new GeneratedKeyHolder();
		jdbcTemplate.update(connection -> {
			PreparedStatement preparedStatement = connection.prepareStatement(
				"INSERT INTO users (email, password, name) VALUES (?, ?, ?)",
				Statement.RETURN_GENERATED_KEYS
			);
			preparedStatement.setString(1, email);
			preparedStatement.setString(2, password);
			preparedStatement.setString(3, name);
			return preparedStatement;
		}, keyHolder);
		return keyHolder.getKey().longValue();
	}

	public boolean existsByEmailAndPassword(String email, String password) {
		Integer count = jdbcTemplate.queryForObject(
			"SELECT COUNT(*) FROM users WHERE email = ? AND password = ?",
			Integer.class,
			email,
			password
		);
		return count != null && count > 0;
	}

	public String findNameByEmail(String email) {
		return jdbcTemplate.queryForObject(
			"SELECT name FROM users WHERE email = ?",
			String.class,
			email
		);
	}

	public String findPasswordByEmail(String email) {
		List<String> passwords = jdbcTemplate.query(
			"SELECT password FROM users WHERE email = ? LIMIT 1",
			(resultSet, rowNumber) -> resultSet.getString("password"),
			email
		);
		return passwords.isEmpty() ? null : passwords.get(0);
	}

	public Long findIdByEmail(String email) {
		if (email == null || email.isBlank()) {
			return null;
		}

		List<Long> userIds = jdbcTemplate.query(
			"SELECT id FROM users WHERE email = ? LIMIT 1",
			(resultSet, rowNumber) -> resultSet.getLong("id"),
			email
		);

		return userIds.isEmpty() ? null : userIds.get(0);
	}

	public void updateSocialUser(long userId, String email, String name, String profileImageUrl) {
		jdbcTemplate.update(
			"UPDATE users SET email = COALESCE(?, email), name = ?, profile_image_url = ? WHERE id = ?",
			email,
			name,
			profileImageUrl,
			userId
		);
	}

	public UserProfileResponse findProfileByEmail(String email) {
		String sql = """
			SELECT u.id, u.name, u.email, u.profile_image_url,
			       up.nickname, up.phone, up.birth_date, up.gender,
			       up.height, up.weight, up.activity_level, up.health_goal, up.allergy,
			       up.contact_email,
			       COALESCE(sa.provider, 'LOCAL') AS provider
			FROM users u
			LEFT JOIN user_profiles up ON up.id = u.id
			LEFT JOIN social_accounts sa ON sa.user_id = u.id
			WHERE u.email = ?
			LIMIT 1
			""";
		return jdbcTemplate.queryForObject(sql, (rs, rowNum) -> new UserProfileResponse(
			rs.getLong("id"),
			rs.getString("name"),
			rs.getString("nickname"),
			rs.getString("email"),
			rs.getString("phone"),
			rs.getString("profile_image_url"),
			rs.getString("birth_date"),
			rs.getString("gender"),
			rs.getObject("height", Double.class),
			rs.getObject("weight", Double.class),
			rs.getString("activity_level"),
			rs.getString("health_goal"),
			rs.getString("allergy"),
			rs.getString("contact_email"),
			rs.getString("provider")
		), email);
	}

	public void updateName(String email, String name) {
		jdbcTemplate.update("UPDATE users SET name = ? WHERE email = ?", name, email);
	}

	public void updateNameById(Long id, String name) {
		jdbcTemplate.update("UPDATE users SET name = ? WHERE id = ?", name, id);
	}

	public boolean existsByEmailAndNameLocal(String name, String email) {
		Integer count = jdbcTemplate.queryForObject(
			"SELECT COUNT(*) FROM users WHERE email = ? AND name = ? AND password IS NOT NULL",
			Integer.class,
			email,
			name
		);
		return count != null && count > 0;
	}

	public void updatePasswordByEmail(String email, String password) {
		jdbcTemplate.update("UPDATE users SET password = ? WHERE email = ?", password, email);
	}

	public UserProfileResponse findProfileById(Long id) {
		String sql = """
			SELECT u.id, u.name, u.email, u.profile_image_url,
			       up.nickname, up.phone, up.birth_date, up.gender,
			       up.height, up.weight, up.activity_level, up.health_goal, up.allergy,
			       up.contact_email,
			       COALESCE(sa.provider, 'LOCAL') AS provider
			FROM users u
			LEFT JOIN user_profiles up ON up.id = u.id
			LEFT JOIN social_accounts sa ON sa.user_id = u.id
			WHERE u.id = ?
			LIMIT 1
			""";
		return jdbcTemplate.queryForObject(sql, (rs, rowNum) -> new UserProfileResponse(
			rs.getLong("id"),
			rs.getString("name"),
			rs.getString("nickname"),
			rs.getString("email"),
			rs.getString("phone"),
			rs.getString("profile_image_url"),
			rs.getString("birth_date"),
			rs.getString("gender"),
			rs.getObject("height", Double.class),
			rs.getObject("weight", Double.class),
			rs.getString("activity_level"),
			rs.getString("health_goal"),
			rs.getString("allergy"),
			rs.getString("contact_email"),
			rs.getString("provider")
		), id);
	}

	public long insertSocialUser(String email, String name, String profileImageUrl) {
		KeyHolder keyHolder = new GeneratedKeyHolder();
		jdbcTemplate.update(connection -> {
			PreparedStatement preparedStatement = connection.prepareStatement(
				"INSERT INTO users (email, password, name, profile_image_url) VALUES (?, NULL, ?, ?)",
				Statement.RETURN_GENERATED_KEYS
			);
			preparedStatement.setString(1, email);
			preparedStatement.setString(2, name);
			preparedStatement.setString(3, profileImageUrl);
			return preparedStatement;
		}, keyHolder);

		return keyHolder.getKey().longValue();
	}
}
