package com.medimeal.backend.domain.medication.dto;

import java.time.LocalDate;
import java.util.List;

public record UpdateMedicationScheduleRequest(LocalDate startDate, LocalDate endDate, Integer intervalDays,
		List<String> doseTimes, String dosage, String memo) {
}
