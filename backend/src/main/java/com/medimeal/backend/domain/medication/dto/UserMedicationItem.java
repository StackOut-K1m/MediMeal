package com.medimeal.backend.domain.medication.dto;

import java.time.LocalDate;
import java.util.List;

public record UserMedicationItem(Long userMedicationId, Long medicationId, String entpName, String itemName,
		String itemSeq, String efcyQesitm, String useMethodQesitm, String atpnWarnQesitm, String atpnQesitm,
		String intrcQesitm, String seQesitm, String depositMethodQesitm, String itemImage, String openDe,
		String updateDe, String source, String dosage, String doseTime, String memo, LocalDate startDate,
		LocalDate endDate, Integer intervalDays, List<String> doseTimes, boolean favorite) {
}
