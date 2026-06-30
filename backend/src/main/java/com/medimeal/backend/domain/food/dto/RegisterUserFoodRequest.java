package com.medimeal.backend.domain.food.dto;

import java.time.LocalDate;
import java.util.List;

public record RegisterUserFoodRequest(Long foodId, String memo, String quantity, Double amount, String amountUnit,
		Boolean favorite, LocalDate startDate, LocalDate endDate, Integer intervalDays, List<String> mealTimes) {
}
