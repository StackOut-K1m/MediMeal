package com.medimeal.backend.domain.food.dto;

public record FoodDetailData(
	Long foodId,
	String externalId,
	String name,
	String category,
	Double servingSize,
	String servingUnit,
	Double calories,
	Double carbohydrate,
	Double protein,
	
	Double fat,
	Double sodium,
	Double sugars,
	String source
) {
	public FoodDetailResponse toResponse() {
		return new FoodDetailResponse(
			foodId,
			externalId,
			name,
			category,
			servingSize,
			servingUnit,
			new FoodNutrientDto(calories, carbohydrate, protein, fat, sodium, sugars),
			source
		);
	}
}
