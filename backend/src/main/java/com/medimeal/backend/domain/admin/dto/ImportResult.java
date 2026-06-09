package com.medimeal.backend.domain.admin.dto;

public record ImportResult(
	String target,
	int totalCount,
	int importedCount,
	int pages
) {
}
