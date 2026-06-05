package com.medimeal.backend.domain.medication.dto;

public record UserMedicationItem(
	Long userMedicationId,
	Long medicationId,
	String entpName,
	String itemName,
	String itemSeq,
	String efcyQesitm,
	String useMethodQesitm,
	String atpnWarnQesitm,
	String atpnQesitm,
	String intrcQesitm,
	String seQesitm,
	String depositMethodQesitm,
	String openDe,
	String updateDe,
	String source
) {
}
