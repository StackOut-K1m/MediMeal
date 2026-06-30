package com.medimeal.backend.domain.diet.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.medimeal.backend.domain.diet.dto.DietJsonEntry;

/** diets 테이블의 JSON 컬럼 직렬화 형식을 한곳에서 관리한다. */
@Service
public class DietJsonService {

	private final ObjectMapper objectMapper;

	public DietJsonService(ObjectMapper objectMapper) {
		this.objectMapper = objectMapper;
	}

	public List<DietJsonEntry> readEntries(String json) {
		if (json == null || json.isBlank()) {
			return new ArrayList<>();
		}

		try {
			return objectMapper.readValue(json, new TypeReference<List<DietJsonEntry>>() {
			});
		} catch (JsonProcessingException exception) {
			throw new IllegalStateException("diet json parse failed.", exception);
		}
	}

	public String writeEntries(List<DietJsonEntry> entries) {
		try {
			return objectMapper.writeValueAsString(entries == null ? List.of() : entries);
		} catch (JsonProcessingException exception) {
			throw new IllegalStateException("diet json write failed.", exception);
		}
	}
}
