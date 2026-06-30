package com.medimeal.backend.domain.medication.dto;

import java.time.LocalDate;
import java.util.List;

public record MedicationCalendarDay(LocalDate date, List<ScheduledMedicationItem> medications) {
}
