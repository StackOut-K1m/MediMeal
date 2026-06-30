package com.medimeal.backend.domain.diet.dto;

public record RecentFoodItem(
	Long id,
	Long foodId,
	String name,
	Double calories,
	Double servingWeight,
	Double amount,
	String amountUnit
) {
}
