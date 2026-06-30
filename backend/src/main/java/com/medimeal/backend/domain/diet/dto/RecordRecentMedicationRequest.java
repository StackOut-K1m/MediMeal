package com.medimeal.backend.domain.diet.dto;

// 정기 복용 등록 등에서 명시적으로 최근 약을 기록할 때 사용.
public record RecordRecentMedicationRequest(String itemSeq, String dosage) {
}
