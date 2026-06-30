package com.medimeal.backend.domain.auth.dto;

public class ForgotPasswordRequest {

	private String name;
	private String email;

	public ForgotPasswordRequest() {
	}

	public ForgotPasswordRequest(String name, String email) {
		this.name = name;
		this.email = email;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
	}
}
