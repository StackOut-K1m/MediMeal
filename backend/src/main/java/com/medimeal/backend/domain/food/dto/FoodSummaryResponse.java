package com.medimeal.backend.domain.food.dto;

public record FoodSummaryResponse(Long foodId, String externalId, String name, String category, Double servingSize,
		String servingUnit, Double servingWeight, Double calories, Double carbohydrate, Double protein, Double fat,
		Double sodium, String source) {
}
