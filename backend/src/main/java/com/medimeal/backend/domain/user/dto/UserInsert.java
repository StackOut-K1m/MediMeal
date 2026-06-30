package com.medimeal.backend.domain.user.dto;

// MyBatis useGeneratedKeys로 생성된 id를 돌려받기 위한 INSERT 파라미터 객체
public class UserInsert {

	private Long id;
	private String email;
	private String password;
	private String name;
	private String profileImageUrl;

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
	}

	public String getPassword() {
		return password;
	}

	public void setPassword(String password) {
		this.password = password;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getProfileImageUrl() {
		return profileImageUrl;
	}

	public void setProfileImageUrl(String profileImageUrl) {
		this.profileImageUrl = profileImageUrl;
	}
}
