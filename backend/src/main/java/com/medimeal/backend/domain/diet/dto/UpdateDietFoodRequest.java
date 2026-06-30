package com.medimeal.backend.domain.diet.dto;

import java.time.LocalDate;

public record UpdateDietFoodRequest(
	LocalDate date,
	String time,
	Double quantity,
	String memo,
	Double amount,
	String amountUnit
) {
}
