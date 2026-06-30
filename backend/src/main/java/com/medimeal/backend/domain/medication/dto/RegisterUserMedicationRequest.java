package com.medimeal.backend.domain.medication.dto;

import java.time.LocalDate;
import java.util.List;

public record RegisterUserMedicationRequest(MedicationSnapshot medication, String dosage, String doseTime, String memo,
		LocalDate startDate, LocalDate endDate, Integer intervalDays, List<String> doseTimes, Boolean favorite) {
}
