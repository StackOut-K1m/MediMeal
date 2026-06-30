package com.medimeal.backend.domain.user.dto;

public record NutritionGoalResponse(Double calories, Double carbohydrate, Double protein, Double fat, Double sodium,
		boolean custom) {
}
