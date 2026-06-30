package com.medimeal.backend.domain.food.dto;

import java.time.LocalDate;
import java.util.List;

public record UpdateFoodScheduleRequest(LocalDate startDate, LocalDate endDate, Integer intervalDays,
		List<String> mealTimes, String quantity, Double amount, String amountUnit, String memo) {
}
