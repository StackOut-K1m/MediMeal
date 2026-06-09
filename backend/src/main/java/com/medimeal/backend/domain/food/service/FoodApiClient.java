package com.medimeal.backend.domain.food.service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.medimeal.backend.domain.food.dto.FoodApiResponse;
import com.medimeal.backend.domain.food.dto.FoodSearchResponse;
import com.medimeal.backend.domain.food.dto.FoodSnapshot;

@Service
public class FoodApiClient {

	private final RestClient restClient;
	private final ObjectMapper objectMapper;
	private final String baseUrl;
	private final String serviceKey;

	public FoodApiClient(
		ObjectMapper objectMapper,
		@Value("${food.api.base-url}") String baseUrl,
		@Value("${food.api.service-key}") String serviceKey
	) {
		this.restClient = RestClient.create();
		this.objectMapper = objectMapper;
		this.baseUrl = baseUrl;
		this.serviceKey = serviceKey;
	}

	public FoodSearchResponse searchByFoodName(String keyword, int page, int size) {
		FoodApiResponse response = request(Map.of("FOOD_NM_KR", keyword), page, size);
		List<FoodSnapshot> snapshots = extractItems(response);
		List<com.medimeal.backend.domain.food.dto.FoodSummaryResponse> items = snapshots.stream()
			.map(FoodSnapshot::toSummaryResponse)
			.toList();
		int totalCount = response != null && response.body() != null ? response.body().totalCount() : 0;
		return new FoodSearchResponse(items, page, size, totalCount);
	}

	public FoodApiResponse fetchPage(int page, int size) {
		return request(Map.of(), page, size);
	}

	public FoodSnapshot findByFoodCode(String foodCd) {
		FoodApiResponse response = request(Map.of("FOOD_CD", foodCd), 1, 1);
		List<FoodSnapshot> items = extractItems(response);
		return items.isEmpty() ? null : items.get(0);
	}

	private FoodApiResponse request(Map<String, String> params, int page, int size) {
		UriComponentsBuilder uriBuilder = UriComponentsBuilder.fromUriString(baseUrl)
			.queryParam("serviceKey", serviceKey)
			.queryParam("pageNo", page)
			.queryParam("numOfRows", size)
			.queryParam("type", "json");

		for (Map.Entry<String, String> entry : params.entrySet()) {
			uriBuilder.queryParam(entry.getKey(), entry.getValue());
		}

		return restClient.get()
			.uri(uriBuilder.build().encode().toUri())
			.retrieve()
			.body(FoodApiResponse.class);
	}

	@SuppressWarnings("unchecked")
	public List<FoodSnapshot> extractItems(FoodApiResponse response) {
		if (response == null || response.body() == null || response.body().items() == null) {
			return List.of();
		}

		for (FoodSnapshot item : response.body().items()) {
			Map<String, Object> raw = objectMapper.convertValue(item, LinkedHashMap.class);
			item.attachRawPayload(raw, objectMapper);
			item.setSource("FOOD_NTR_CPNT_DB");
		}

		return response.body().items();
	}
}
