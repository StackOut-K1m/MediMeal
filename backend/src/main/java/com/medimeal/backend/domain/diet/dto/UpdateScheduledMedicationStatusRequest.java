package com.medimeal.backend.domain.diet.dto;

import java.time.LocalDate;

public record UpdateScheduledMedicationStatusRequest(
	LocalDate date,
	Long userMedicationId,
	Boolean taken
) {
}
