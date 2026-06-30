package com.medimeal.backend.domain.medication.dto;

import java.util.List;

public record MedicationCalendarResponse(int year, int month, List<MedicationCalendarDay> days) {
}
