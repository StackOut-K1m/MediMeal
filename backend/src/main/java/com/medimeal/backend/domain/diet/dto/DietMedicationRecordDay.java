package com.medimeal.backend.domain.diet.dto;

import java.time.LocalDate;
import java.util.List;

public record DietMedicationRecordDay(
	LocalDate date,
	List<DietMedicationRecordItem> medications
) {
}
