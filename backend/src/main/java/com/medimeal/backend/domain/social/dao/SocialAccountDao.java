package com.medimeal.backend.domain.social.dao;

import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class SocialAccountDao {

	private final JdbcTemplate jdbcTemplate;

	public SocialAccountDao(JdbcTemplate jdbcTemplate) {
		this.jdbcTemplate = jdbcTemplate;
	}

	public Long findUserId(String provider, String providerUserId) {
		List<Long> userIds = jdbcTemplate.query(
			"SELECT user_id FROM social_accounts WHERE provider = ? AND provider_user_id = ?",
			(resultSet, rowNumber) -> resultSet.getLong("user_id"),
			provider,
			providerUserId
		);

		return userIds.isEmpty() ? null : userIds.get(0);
	}

	public boolean exists(String provider, String providerUserId) {
		Integer count = jdbcTemplate.queryForObject(
			"SELECT COUNT(*) FROM social_accounts WHERE provider = ? AND provider_user_id = ?",
			Integer.class,
			provider,
			providerUserId
		);
		return count != null && count > 0;
	}

	public void updateEmail(String provider, String providerUserId, String email) {
		jdbcTemplate.update(
			"UPDATE social_accounts SET email = ? WHERE provider = ? AND provider_user_id = ?",
			email,
			provider,
			providerUserId
		);
	}

	public void insert(long userId, String provider, String providerUserId, String email) {
		jdbcTemplate.update(
			"INSERT INTO social_accounts (user_id, provider, provider_user_id, email) VALUES (?, ?, ?, ?)",
			userId,
			provider,
			providerUserId,
			email
		);
	}
}
