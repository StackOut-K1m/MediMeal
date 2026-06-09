package com.medimeal.backend.domain.community.dto;

/**
 * 댓글 INSERT 시 자동 생성된 id를 회수하기 위한 가변 파라미터 객체 (useGeneratedKeys).
 */
public class CommentInsert {

	private Long id;
	private Long postId;
	private Long userId;
	private String content;

	public CommentInsert(Long postId, Long userId, String content) {
		this.postId = postId;
		this.userId = userId;
		this.content = content;
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public Long getPostId() {
		return postId;
	}

	public Long getUserId() {
		return userId;
	}

	public String getContent() {
		return content;
	}
}
