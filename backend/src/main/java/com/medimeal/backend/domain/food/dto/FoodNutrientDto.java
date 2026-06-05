package com.medimeal.backend.domain.food.dto;

public record FoodNutrientDto(
	Double calories,
	Double carbohydrate,
	Double protein,
	Double fat,
	Double sodium,
	Double sugars
) {
}
