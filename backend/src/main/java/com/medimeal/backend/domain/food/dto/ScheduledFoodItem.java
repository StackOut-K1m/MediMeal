package com.medimeal.backend.domain.food.dto;

import java.util.List;

public record ScheduledFoodItem(Long userFoodId, Long foodId, String name, String category, Double servingWeight,
		Double calories, Double carbohydrate, Double protein, Double fat, Double sodium, String quantity, Double amount,
		String amountUnit, List<String> mealTimes) {
}
