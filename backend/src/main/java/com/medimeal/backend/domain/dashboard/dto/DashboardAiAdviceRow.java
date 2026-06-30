package com.medimeal.backend.domain.dashboard.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record DashboardAiAdviceRow(
	Long id,
	Long userId,
	LocalDate adviceDate,
	String inputHash,
	String promptVersion,
	String modelName,
	String adviceJson,
	LocalDateTime generatedAt
) {
}
