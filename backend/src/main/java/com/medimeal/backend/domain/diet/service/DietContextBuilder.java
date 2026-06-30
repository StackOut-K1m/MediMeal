package com.medimeal.backend.domain.diet.service;

import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.medimeal.backend.domain.diet.dto.DietJsonEntry;
import com.medimeal.backend.domain.diet.dto.DietResponse;

@Service
public class DietContextBuilder {

	public String build(Map<String, Object> userProfile, DietResponse diet,
		List<Map<String, Object>> scheduledMedications) {
		StringBuilder builder = new StringBuilder();
		builder.append("사용자 프로필: ").append(userProfile).append('\n');
		builder.append("식단 날짜: ").append(diet.dietDate()).append('\n');
		appendEntries(builder, "섭취 음식", diet.consumedFoods());
		appendEntries(builder, "당일 복약 기록", diet.currentMedications());
		appendScheduledMedications(builder, scheduledMedications);
		return builder.toString();
	}

	private void appendEntries(StringBuilder builder, String title, List<DietJsonEntry> entries) {
		builder.append(title).append(':').append('\n');
		if (entries == null || entries.isEmpty()) {
			builder.append("- 없음").append('\n');
			return;
		}

		for (DietJsonEntry entry : entries) {
			builder.append("- 시간: ").append(entry.time())
				.append(", 데이터: ").append(entry.data())
				.append('\n');
		}
	}

	private void appendScheduledMedications(StringBuilder builder, List<Map<String, Object>> medications) {
		builder.append("정기 복용 예정 약:").append('\n');
		if (medications == null || medications.isEmpty()) {
			builder.append("- 없음").append('\n');
			return;
		}

		for (Map<String, Object> medication : medications) {
			builder.append("- ").append(medication).append('\n');
		}
	}
}
