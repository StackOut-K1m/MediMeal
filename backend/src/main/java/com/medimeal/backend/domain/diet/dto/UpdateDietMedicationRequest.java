package com.medimeal.backend.domain.diet.dto;

import java.time.LocalDate;

public record UpdateDietMedicationRequest(
	LocalDate date,
	String time,
	String dosage,
	String memo,
	Boolean taken
) {
}
