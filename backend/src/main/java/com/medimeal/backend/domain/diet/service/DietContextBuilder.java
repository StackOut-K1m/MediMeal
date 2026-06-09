package com.medimeal.backend.domain.diet.service;

import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.medimeal.backend.domain.diet.dto.DietJsonEntry;
import com.medimeal.backend.domain.diet.dto.DietResponse;

@Service
public class DietContextBuilder {

	public String build(Map<String, Object> userProfile, DietResponse diet) {
		StringBuilder builder = new StringBuilder();
		builder.append("사용자 프로필: ").append(userProfile).append('\n');
		builder.append("식단 날짜: ").append(diet.dietDate()).append('\n');
		appendEntries(builder, "섭취 식품", diet.consumedFoods());
		appendEntries(builder, "복용 약물", diet.currentMedications());
		return builder.toString();
	}

	private void appendEntries(StringBuilder builder, String title, List<DietJsonEntry> entries) {
		builder.append(title).append(":").append('\n');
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
}
