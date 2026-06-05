package com.medimeal.backend.domain.medication.dto;

import java.util.List;

public record UserMedicationResponse(
	Long userId,
	List<UserMedicationItem> items
) {
}
