package com.medimeal.backend.domain.diet.dto;

import java.util.Map;

public record DietJsonEntry(
	String time,
	String source,
	Map<String, Object> data
) {
}
