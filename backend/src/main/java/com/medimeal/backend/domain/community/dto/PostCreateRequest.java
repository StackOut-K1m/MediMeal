package com.medimeal.backend.domain.community.dto;

public class PostCreateRequest {

	private Long userId;
	private String category;
	private String title;
	private String content;

	public PostCreateRequest() {
	}

	public PostCreateRequest(String category, String title, String content) {
		this.category = category;
		this.title = title;
		this.content = content;
	}

	public Long getUserId() {
		return userId;
	}

	public void setUserId(Long userId) {
		this.userId = userId;
	}

	public String getCategory() {
		return category;
	}

	public void setCategory(String category) {
		this.category = category;
	}

	public String getTitle() {
		return title;
	}

	public void setTitle(String title) {
		this.title = title;
	}

	public String getContent() {
		return content;
	}

	public void setContent(String content) {
		this.content = content;
	}
}
