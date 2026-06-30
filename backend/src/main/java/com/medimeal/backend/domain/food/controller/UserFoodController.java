package com.medimeal.backend.domain.food.controller;

import java.util.Map;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.medimeal.backend.domain.food.dto.RegisterUserFoodRequest;
import com.medimeal.backend.domain.food.dto.UpdateFoodScheduleRequest;
import com.medimeal.backend.domain.food.dto.UserFoodResponse;
import com.medimeal.backend.domain.food.service.FoodService;

@RestController
@RequestMapping("/api/users/{userId}/foods")
public class UserFoodController {

	private final FoodService foodService;

	public UserFoodController(FoodService foodService) {
		this.foodService = foodService;
	}

	@GetMapping
	public UserFoodResponse getUserFoods(@PathVariable Long userId) {
		return foodService.getUserFoods(userId);
	}

	@PostMapping
	public Map<String, String> registerUserFood(@PathVariable Long userId,
			@RequestBody RegisterUserFoodRequest request) {
		foodService.registerUserFood(userId, request);
		return Map.of("message", "registered");
	}

	@PutMapping("/{userFoodId}/schedule")
	public Map<String, String> updateFoodSchedule(@PathVariable Long userId, @PathVariable Long userFoodId,
			@RequestBody UpdateFoodScheduleRequest request) {
		foodService.updateFoodSchedule(userId, userFoodId, request);
		return Map.of("message", "updated");
	}

	@DeleteMapping("/{userFoodId}/schedule")
	public Map<String, String> clearFoodSchedule(@PathVariable Long userId, @PathVariable Long userFoodId) {
		foodService.clearFoodSchedule(userId, userFoodId);
		return Map.of("message", "cleared");
	}

	@DeleteMapping("/{userFoodId}")
	public Map<String, String> deleteUserFood(@PathVariable Long userId, @PathVariable Long userFoodId) {
		foodService.deleteUserFood(userId, userFoodId);
		return Map.of("message", "deleted");
	}
}
