package com.medimeal.backend.domain.social.dto;

public class SocialUserProfile {

	private String providerUserId;
	private String email;
	private String nickname;
	private String profileImageUrl;

	public SocialUserProfile() {
	}

	public SocialUserProfile(String providerUserId, String email, String nickname, String profileImageUrl) {
		this.providerUserId = providerUserId;
		this.email = email;
		this.nickname = nickname;
		this.profileImageUrl = profileImageUrl;
	}

	public String getProviderUserId() {
		return providerUserId;
	}

	public void setProviderUserId(String providerUserId) {
		this.providerUserId = providerUserId;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
	}

	public String getNickname() {
		return nickname;
	}

	public void setNickname(String nickname) {
		this.nickname = nickname;
	}

	public String getProfileImageUrl() {
		return profileImageUrl;
	}

	public void setProfileImageUrl(String profileImageUrl) {
		this.profileImageUrl = profileImageUrl;
	}
}
