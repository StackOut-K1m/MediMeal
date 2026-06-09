package com.medimeal.backend.domain.diet.client;

import java.util.Map;

public interface DietFoodClient {

	Map<String, Object> getFoodData(Long foodId);
}
