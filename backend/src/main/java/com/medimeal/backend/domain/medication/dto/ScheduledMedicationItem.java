package com.medimeal.backend.domain.medication.dto;

import java.util.List;

public record ScheduledMedicationItem(Long userMedicationId, Long medicationId, String itemSeq, String itemName,
		String entpName, String dosage, List<String> doseTimes, String atpnWarnQesitm, String atpnQesitm,
		String intrcQesitm, String seQesitm) {
}
