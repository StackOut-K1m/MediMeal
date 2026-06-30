package com.medimeal.backend.domain.food.dto;

import java.time.LocalDate;

public record UserFoodRow(Long userFoodId, Long foodId, String externalId, String name, String category,
		String servingUnit, Double servingWeight, Double calories, Double carbohydrate, Double protein, Double fat,
		Double sodium, Double sugars, String source, String memo, String quantity, Double amount, String amountUnit,
		LocalDate startDate, LocalDate endDate, Integer intervalDays, String mealTimesJson, boolean favorite) {
}
