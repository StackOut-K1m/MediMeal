package com.medimeal.backend.domain.medication.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record MedicationApiResponse(MedicationApiBody body) {

	@JsonIgnoreProperties(ignoreUnknown = true)
	public record MedicationApiBody(
		int pageNo,
		int numOfRows,
		int totalCount,
		List<MedicationSnapshot> items
	) {
	}
}
