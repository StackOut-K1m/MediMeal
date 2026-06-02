package com.medimeal.backend.domain.social.dto;

public record SocialUserProfile(String providerUserId, String email, String nickname, String profileImageUrl) {
}
