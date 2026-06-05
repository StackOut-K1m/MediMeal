package com.medimeal.backend.domain.social.service;

public class EmailAlreadyExistsException extends RuntimeException {

	public EmailAlreadyExistsException(String email) {
		super(email);
	}
}
