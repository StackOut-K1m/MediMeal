package com.medimeal.backend.domain.diet.client;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public interface DietFoodClient {

	Map<String, Object> getFoodData(Long foodId);

	List<Map<String, Object>> getRegisteredScheduleFoodData(Long userId);

	List<Map<String, Object>> getScheduledFoodData(Long userId, LocalDate date);
}
