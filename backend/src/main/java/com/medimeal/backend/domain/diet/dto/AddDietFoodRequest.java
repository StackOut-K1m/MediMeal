package com.medimeal.backend.domain.diet.dto;

import java.time.LocalDate;

public record AddDietFoodRequest(
	LocalDate date,
	Long foodId,
	String time,
	Double quantity,
	String memo,
	Double amount,
	String amountUnit
) {
}
