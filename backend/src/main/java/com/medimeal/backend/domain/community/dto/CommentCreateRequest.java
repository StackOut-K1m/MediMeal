package com.medimeal.backend.domain.community.dto;

public class CommentCreateRequest {

	private String content;

	public CommentCreateRequest() {
	}

	public CommentCreateRequest(String content) {
		this.content = content;
	}

	public String getContent() {
		return content;
	}

	public void setContent(String content) {
		this.content = content;
	}
}
