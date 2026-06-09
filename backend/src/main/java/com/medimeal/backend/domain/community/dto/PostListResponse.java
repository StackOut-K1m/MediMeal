package com.medimeal.backend.domain.community.dto;

import java.util.List;

public class PostListResponse {

	private List<PostSummary> items;
	private int page;
	private int size;
	private long totalCount;
	private int totalPages;

	public PostListResponse() {
	}

	public PostListResponse(List<PostSummary> items, int page, int size, long totalCount, int totalPages) {
		this.items = items;
		this.page = page;
		this.size = size;
		this.totalCount = totalCount;
		this.totalPages = totalPages;
	}

	public List<PostSummary> getItems() {
		return items;
	}

	public void setItems(List<PostSummary> items) {
		this.items = items;
	}

	public int getPage() {
		return page;
	}

	public void setPage(int page) {
		this.page = page;
	}

	public int getSize() {
		return size;
	}

	public void setSize(int size) {
		this.size = size;
	}

	public long getTotalCount() {
		return totalCount;
	}

	public void setTotalCount(long totalCount) {
		this.totalCount = totalCount;
	}

	public int getTotalPages() {
		return totalPages;
	}

	public void setTotalPages(int totalPages) {
		this.totalPages = totalPages;
	}
}
