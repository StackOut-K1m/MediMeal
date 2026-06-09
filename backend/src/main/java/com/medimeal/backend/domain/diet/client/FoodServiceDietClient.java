package com.medimeal.backend.domain.diet.client;

import java.util.Map;

import org.springframework.stereotype.Service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.medimeal.backend.domain.food.dto.FoodDetailResponse;
import com.medimeal.backend.domain.food.service.FoodService;

@Service
public class FoodServiceDietClient implements DietFoodClient {

	private final FoodService foodService;
	private final ObjectMapper objectMapper;

	public FoodServiceDietClient(FoodService foodService, ObjectMapper objectMapper) {
		this.foodService = foodService;
		this.objectMapper = objectMapper;
	}

	@Override
	public Map<String, Object> getFoodData(Long foodId) {
		FoodDetailResponse food = foodService.getDetail(foodId);
		return objectMapper.convertValue(food, new TypeReference<Map<String, Object>>() {
		});
	}
}
