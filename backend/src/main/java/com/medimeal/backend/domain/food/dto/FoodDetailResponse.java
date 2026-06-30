package com.medimeal.backend.domain.food.dto;

public record FoodDetailResponse(Long foodId, String externalId, String name, String category, Double servingSize,
		String servingUnit, Double servingWeight, FoodNutrientDto nutrients, String source) {
}
