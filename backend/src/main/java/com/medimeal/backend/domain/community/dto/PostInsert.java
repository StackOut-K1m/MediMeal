package com.medimeal.backend.domain.community.dto;

/**
 * INSERT 시 자동 생성된 id를 회수하기 위한 가변 파라미터 객체 (useGeneratedKeys).
 * UserInsert와 동일한 용도.
 */
public class PostInsert {

	private Long id;
	private Long userId;
	private String category;
	private String title;
	private String content;

	public PostInsert(Long userId, String category, String title, String content) {
		this.userId = userId;
		this.category = category;
		this.title = title;
		this.content = content;
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public Long getUserId() {
		return userId;
	}

	public String getCategory() {
		return category;
	}

	public String getTitle() {
		return title;
	}

	public String getContent() {
		return content;
	}
}
