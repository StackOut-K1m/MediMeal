package com.medimeal.backend.domain.diet.client;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.medimeal.backend.domain.medication.dto.MedicationSnapshot;
import com.medimeal.backend.domain.medication.service.MedicationService;

@Service
public class MedicationServiceDietClient implements DietMedicationClient {

	private final MedicationService medicationService;
	private final ObjectMapper objectMapper;

	public MedicationServiceDietClient(MedicationService medicationService, ObjectMapper objectMapper) {
		this.medicationService = medicationService;
		this.objectMapper = objectMapper;
	}

	@Override
	public Map<String, Object> getMedicationData(String itemSeq) {
		MedicationSnapshot medication = medicationService.getDetail(itemSeq);
		return toMap(medication);
	}

	@Override
	public List<Map<String, Object>> getUserMedicationData(Long userId) {
		return medicationService.getUserMedications(userId).items().stream()
			.map(this::toMap)
			.toList();
	}

	@Override
	public List<Map<String, Object>> getScheduledMedicationData(Long userId, LocalDate date) {
		return medicationService.getScheduledMedications(userId, date).stream()
			.map(this::toMap)
			.toList();
	}

	private Map<String, Object> toMap(Object value) {
		return objectMapper.convertValue(value, new TypeReference<Map<String, Object>>() {
		});
	}
}
