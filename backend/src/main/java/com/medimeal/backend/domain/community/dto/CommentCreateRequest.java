package com.medimeal.backend.domain.community.dto;

public class CommentCreateRequest {

	private Long userId;
	private String content;

	public CommentCreateRequest() {
	}

	public CommentCreateRequest(String content) {
		this.content = content;
	}

	public Long getUserId() {
		return userId;
	}

	public void setUserId(Long userId) {
		this.userId = userId;
	}

	public String getContent() {
		return content;
	}

	public void setContent(String content) {
		this.content = content;
	}
}
