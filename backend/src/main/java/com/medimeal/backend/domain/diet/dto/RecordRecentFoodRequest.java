package com.medimeal.backend.domain.diet.dto;

// 정기 식품 등록 등에서 명시적으로 최근 식품을 기록할 때 사용.
public record RecordRecentFoodRequest(Long foodId, Double amount, String amountUnit) {
}
