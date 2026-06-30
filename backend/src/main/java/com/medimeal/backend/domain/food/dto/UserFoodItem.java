package com.medimeal.backend.domain.food.dto;

import java.time.LocalDate;
import java.util.List;

public record UserFoodItem(Long userFoodId, Long foodId, String externalId, String name, String category,
		String servingUnit, Double servingWeight, Double calories, Double carbohydrate, Double protein, Double fat,
		Double sodium, Double sugars, String source, String memo, String quantity, Double amount, String amountUnit,
		LocalDate startDate, LocalDate endDate, Integer intervalDays, List<String> mealTimes, boolean favorite) {
}
