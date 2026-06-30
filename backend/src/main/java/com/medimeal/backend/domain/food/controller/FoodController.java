package com.medimeal.backend.domain.food.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.medimeal.backend.domain.food.dto.FoodCalendarResponse;
import com.medimeal.backend.domain.food.dto.FoodDetailResponse;
import com.medimeal.backend.domain.food.dto.FoodSearchResponse;
import com.medimeal.backend.domain.food.service.FoodService;

@RestController
@RequestMapping("/api/foods")
public class FoodController {

	private final FoodService foodService;

	public FoodController(FoodService foodService) {
		this.foodService = foodService;
	}

	@GetMapping("/search")
	public FoodSearchResponse search(@RequestParam String keyword, @RequestParam(defaultValue = "1") int page,
			@RequestParam(defaultValue = "20") int size) {
		return foodService.search(keyword, page, size);
	}

	@GetMapping("/{foodId}")
	public FoodDetailResponse getDetail(@PathVariable Long foodId) {
		return foodService.getDetail(foodId);
	}

	@GetMapping("/external/{foodCd}")
	public FoodDetailResponse getDetailByFoodCode(@PathVariable String foodCd) {
		return foodService.getDetailByFoodCode(foodCd);
	}

	@GetMapping("/{userId}/calendar")
	public FoodCalendarResponse getFoodCalendar(@PathVariable Long userId, @RequestParam int year,
			@RequestParam int month) {
		return foodService.getFoodCalendar(userId, year, month);
	}
}
