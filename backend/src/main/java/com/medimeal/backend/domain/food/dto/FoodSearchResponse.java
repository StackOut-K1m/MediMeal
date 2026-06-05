package com.medimeal.backend.domain.food.dto;

import java.util.List;

public record FoodSearchResponse(
	List<FoodSummaryResponse> items,
	int page,
	int size,
	int totalCount
) {
}
