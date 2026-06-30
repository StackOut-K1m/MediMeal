package com.medimeal.backend.domain.diet.dto;

import java.time.LocalDate;

public record AddDietMedicationRequest(
	LocalDate date,
	String itemSeq,
	String time,
	String dosage,
	String memo
) {
}
