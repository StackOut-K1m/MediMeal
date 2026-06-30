package com.medimeal.backend.domain.medication.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

import com.medimeal.backend.domain.medication.dto.MedicationApiResponse;
import com.medimeal.backend.domain.medication.dto.MedicationSearchResponse;
import com.medimeal.backend.domain.medication.dto.MedicationSnapshot;

@Service
public class MedicationApiClient {

	private final RestClient restClient;
	private final String baseUrl;
	private final String serviceKey;

	public MedicationApiClient(
		@Value("${medication.api.base-url}") String baseUrl,
		@Value("${medication.api.service-key}") String serviceKey
	) {
		this.restClient = RestClient.create();
		this.baseUrl = baseUrl;
		this.serviceKey = serviceKey;
	}

	public MedicationSearchResponse searchByItemName(String itemName, int page, int size) {
		MedicationApiResponse response = request(itemName, null, page, size);
		return toSearchResponse(response, page, size);
	}

	public MedicationApiResponse fetchPage(int page, int size) {
		return request(null, null, page, size);
	}

	public MedicationSnapshot findByItemSeq(String itemSeq) {
		MedicationApiResponse response = request(null, itemSeq, 1, 1);
		List<MedicationSnapshot> items = extractItems(response);
		return items.isEmpty() ? null : items.get(0);
	}

	private MedicationApiResponse request(String itemName, String itemSeq, int page, int size) {
		UriComponentsBuilder uriBuilder = UriComponentsBuilder.fromUriString(baseUrl)
			.queryParam("ServiceKey", serviceKey)
			.queryParam("pageNo", page)
			.queryParam("numOfRows", size)
			.queryParam("type", "json");

		if (itemName != null && !itemName.isBlank()) {
			uriBuilder.queryParam("itemName", itemName);
		}
		if (itemSeq != null && !itemSeq.isBlank()) {
			uriBuilder.queryParam("itemSeq", itemSeq);
		}

		return restClient.get()
			.uri(uriBuilder.build().encode().toUri())
			.retrieve()
			.body(MedicationApiResponse.class);
	}

	private MedicationSearchResponse toSearchResponse(MedicationApiResponse response, int page, int size) {
		List<MedicationSnapshot> items = extractItems(response);
		int totalCount = response != null && response.body() != null ? response.body().totalCount() : 0;
		return new MedicationSearchResponse(items, page, size, totalCount);
	}

	public List<MedicationSnapshot> extractItems(MedicationApiResponse response) {
		if (response == null || response.body() == null || response.body().items() == null) {
			return List.of();
		}

		return response.body().items();
	}
}
