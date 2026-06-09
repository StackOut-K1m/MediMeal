package com.medimeal.backend.domain.diet.client;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.stereotype.Service;

@Service
public class StubDietFoodClient implements DietFoodClient {

	@Override
	public Map<String, Object> getFoodData(Long foodId) {
		Map<String, Object> nutrients = new LinkedHashMap<>();
		nutrients.put("calories", 0.0);
		nutrients.put("carbohydrate", 0.0);
		nutrients.put("protein", 0.0);
		nutrients.put("fat", 0.0);
		nutrients.put("sodium", 0.0);
		nutrients.put("sugars", 0.0);

		Map<String, Object> food = new LinkedHashMap<>();
		food.put("foodId", foodId);
		food.put("name", "stub food");
		food.put("category", "stub");
		food.put("nutrients", nutrients);
		food.put("source", "STUB");
		return food;
	}
}
