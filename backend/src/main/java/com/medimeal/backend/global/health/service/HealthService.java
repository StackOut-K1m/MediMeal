package com.medimeal.backend.global.health.service;

import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class HealthService {

	private final JdbcTemplate jdbcTemplate;

	public HealthService(JdbcTemplate jdbcTemplate) {
		this.jdbcTemplate = jdbcTemplate;
	}

	public Map<String, String> check() {
		try {
			jdbcTemplate.queryForObject("SELECT 1", Integer.class);
			return Map.of(
				"backend", "UP",
				"database", "UP"
			);
		} catch (Exception exception) {
			return Map.of(
				"backend", "UP",
				"database", "DOWN"
			);
		}
	}
}
