package com.medimeal.backend.domain.diet.dto;

// 최근 사용 약 목록 항목 (recent_medications + medications 조인 결과)
public record RecentMedicationItem(
	Long id,
	String itemSeq,
	String itemName,
	String entpName,
	String efcyQesitm,
	String itemImage,
	String source,
	String dosage
) {
}
