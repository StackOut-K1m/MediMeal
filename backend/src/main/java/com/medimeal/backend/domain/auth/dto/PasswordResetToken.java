package com.medimeal.backend.domain.auth.dto;

import java.time.Instant;

public class PasswordResetToken {

	private String email;
	private Instant expiresAt;

	public PasswordResetToken() {
	}

	public PasswordResetToken(String email, Instant expiresAt) {
		this.email = email;
		this.expiresAt = expiresAt;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
	}

	public Instant getExpiresAt() {
		return expiresAt;
	}

	public void setExpiresAt(Instant expiresAt) {
		this.expiresAt = expiresAt;
	}
}
