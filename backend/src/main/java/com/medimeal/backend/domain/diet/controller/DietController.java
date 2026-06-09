package com.medimeal.backend.domain.diet.controller;

import java.time.LocalDate;
import java.util.Map;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.medimeal.backend.domain.diet.dto.AddDietFoodRequest;
import com.medimeal.backend.domain.diet.dto.AddDietMedicationRequest;
import com.medimeal.backend.domain.diet.dto.DietResponse;
import com.medimeal.backend.domain.diet.service.DietService;

@RestController
@RequestMapping("/api/diets")
public class DietController {

	private final DietService dietService;

	public DietController(DietService dietService) {
		this.dietService = dietService;
	}

	@GetMapping("/{userId}")
	public DietResponse getDiet(
		@PathVariable Long userId,
		@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
	) {
		return dietService.getDiet(userId, date);
	}

	@PostMapping("/{userId}/foods")
	public DietResponse addFood(@PathVariable Long userId, @RequestBody AddDietFoodRequest request) {
		return dietService.addFood(userId, request);
	}

	@DeleteMapping("/{userId}/foods/{entryId}")
	public DietResponse deleteFood(
		@PathVariable Long userId,
		@PathVariable String entryId,
		@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
	) {
		return dietService.deleteFood(userId, date, entryId);
	}

	@PostMapping("/{userId}/medications")
	public DietResponse addMedication(@PathVariable Long userId, @RequestBody AddDietMedicationRequest request) {
		return dietService.addMedication(userId, request);
	}

	@PostMapping("/{userId}/medications/sync")
	public DietResponse syncUserMedications(
		@PathVariable Long userId,
		@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
	) {
		return dietService.syncUserMedications(userId, date);
	}

	@GetMapping("/{userId}/context")
	public Map<String, String> getContext(
		@PathVariable Long userId,
		@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
	) {
		return Map.of("context", dietService.buildContext(userId, date));
	}
}
