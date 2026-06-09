package com.medimeal.backend.domain.diet.dto;

import java.time.LocalDate;
import java.util.List;

public record DietResponse(
	Long id,
	Long userId,
	LocalDate dietDate,
	List<DietJsonEntry> consumedFoods,
	List<DietJsonEntry> currentMedications
) {
}
