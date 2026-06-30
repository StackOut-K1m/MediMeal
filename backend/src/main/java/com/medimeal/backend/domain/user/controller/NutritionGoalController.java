package com.medimeal.backend.domain.user.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.medimeal.backend.domain.user.dto.NutritionGoalRequest;
import com.medimeal.backend.domain.user.dto.NutritionGoalResponse;
import com.medimeal.backend.domain.user.service.NutritionGoalService;

@RestController
@RequestMapping("/api/users/{userId}/nutrition-goal")
public class NutritionGoalController {

	private final NutritionGoalService nutritionGoalService;

	public NutritionGoalController(NutritionGoalService nutritionGoalService) {
		this.nutritionGoalService = nutritionGoalService;
	}

	@GetMapping
	public NutritionGoalResponse getGoal(@PathVariable Long userId) {
		return nutritionGoalService.getGoal(userId);
	}

	@PutMapping
	public NutritionGoalResponse saveGoal(@PathVariable Long userId, @RequestBody NutritionGoalRequest request) {
		return nutritionGoalService.saveGoal(userId, request);
	}
}
