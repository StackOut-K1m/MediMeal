package com.medimeal.backend.domain.diet.client;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.medimeal.backend.domain.food.dto.FoodDetailResponse;
import com.medimeal.backend.domain.food.dto.ScheduledFoodItem;
import com.medimeal.backend.domain.food.dto.UserFoodItem;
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

	@Override
	public List<Map<String, Object>> getRegisteredScheduleFoodData(Long userId) {
		List<Map<String, Object>> result = new ArrayList<>();
		for (UserFoodItem item : foodService.getUserFoods(userId).items()) {
			if (item.startDate() == null) {
				continue;
			}
			Map<String, Object> data = new LinkedHashMap<>();
			data.put("foodId", item.foodId());
			data.put("name", item.name());
			data.put("calories", item.calories());
			data.put("servingWeight", item.servingWeight());
			data.put("amount", item.amount());
			data.put("amountUnit", item.amountUnit());
			result.add(data);
		}
		return result;
	}

	@Override
	public List<Map<String, Object>> getScheduledFoodData(Long userId, LocalDate date) {
		List<Map<String, Object>> result = new ArrayList<>();
		for (ScheduledFoodItem item : foodService.getScheduledFoods(userId, date)) {
			if (item.foodId() == null) {
				continue;
			}
			// 식단 기록에 들어가는 음식과 동일한 영양 스냅샷을 사용한다.
			Map<String, Object> data = new LinkedHashMap<>(getFoodData(item.foodId()));
			data.put("userFoodId", item.userFoodId());
			data.put("mealTimes", item.mealTimes());
			if (item.servingWeight() != null) {
				data.put("servingWeight", item.servingWeight());
			}
			if (item.quantity() != null) {
				data.put("scheduledQuantity", item.quantity());
			}
			if (item.amount() != null) {
				data.put("scheduledAmount", item.amount());
			}
			if (item.amountUnit() != null) {
				data.put("scheduledAmountUnit", item.amountUnit());
			}
			result.add(data);
		}
		return result;
	}
}
