package com.medimeal.backend.domain.social.dto;

public record SocialSignupConfirmRequest(String token, boolean termsAccepted, boolean privacyAccepted,
		String contactEmail) {
}
