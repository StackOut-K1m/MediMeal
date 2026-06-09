package com.medimeal.backend.domain.food.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record FoodApiResponse(
	FoodApiHeader header,
	FoodApiBody body
) {

	@JsonIgnoreProperties(ignoreUnknown = true)
	public record FoodApiHeader(String resultCode, String resultMsg) {
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	public record FoodApiBody(
		int pageNo,
		int totalCount,
		int numOfRows,
		List<FoodSnapshot> items
	) {
	}
}
