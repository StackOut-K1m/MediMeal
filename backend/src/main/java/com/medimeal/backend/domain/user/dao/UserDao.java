package com.medimeal.backend.domain.user.dao;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class UserDao {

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

	public void insertLocalUser(String name, String email, String password) {
		jdbcTemplate.update(
			"INSERT INTO users (email, password, name) VALUES (?, ?, ?)",
			email,
			password,
			name
		);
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
