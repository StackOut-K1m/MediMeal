package com.medimeal.backend.domain.medication.dto;

import java.util.List;

public record MedicationSearchResponse(
	List<MedicationSnapshot> items,
	int page,
	int size,
	int totalCount
) {
}
