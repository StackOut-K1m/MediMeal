package com.medimeal.backend.domain.diet.client;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public interface DietMedicationClient {

	Map<String, Object> getMedicationData(String itemSeq);

	List<Map<String, Object>> getUserMedicationData(Long userId);

	List<Map<String, Object>> getScheduledMedicationData(Long userId, LocalDate date);
}
