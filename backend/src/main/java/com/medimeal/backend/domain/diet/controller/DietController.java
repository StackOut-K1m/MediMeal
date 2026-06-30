package com.medimeal.backend.domain.diet.controller;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.medimeal.backend.domain.diet.dto.AddDietFoodRequest;
import com.medimeal.backend.domain.diet.dto.AddDietMedicationRequest;
import com.medimeal.backend.domain.diet.dto.DietMedicationRecordDay;
import com.medimeal.backend.domain.diet.dto.DietResponse;
import com.medimeal.backend.domain.diet.dto.RecentFoodItem;
import com.medimeal.backend.domain.diet.dto.RecentMedicationItem;
import com.medimeal.backend.domain.diet.dto.RecordRecentFoodRequest;
import com.medimeal.backend.domain.diet.dto.RecordRecentMedicationRequest;
import com.medimeal.backend.domain.diet.dto.UpdateDietFoodRequest;
import com.medimeal.backend.domain.diet.dto.UpdateDietMedicationRequest;
import com.medimeal.backend.domain.diet.dto.UpdateScheduledMedicationStatusRequest;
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

	@GetMapping("/{userId}/recent-foods")
	public List<RecentFoodItem> getRecentFoods(
		@PathVariable Long userId,
		@RequestParam(defaultValue = "8") int limit
	) {
		return dietService.getRecentFoods(userId, limit);
	}

	@PostMapping("/{userId}/recent-foods")
	public Map<String, String> recordRecentFood(@PathVariable Long userId,
		@RequestBody RecordRecentFoodRequest request) {
		dietService.recordRecentFood(userId, request.foodId(), request.amount(), request.amountUnit());
		return Map.of("message", "recorded");
	}

	@DeleteMapping("/{userId}/recent-foods/{id}")
	public Map<String, String> deleteRecentFood(@PathVariable Long userId, @PathVariable Long id) {
		dietService.deleteRecentFood(userId, id);
		return Map.of("message", "deleted");
	}

	@GetMapping("/{userId}/recent-medications")
	public List<RecentMedicationItem> getRecentMedications(
		@PathVariable Long userId,
		@RequestParam(defaultValue = "8") int limit
	) {
		return dietService.getRecentMedications(userId, limit);
	}

	@PostMapping("/{userId}/recent-medications")
	public Map<String, String> recordRecentMedication(@PathVariable Long userId,
		@RequestBody RecordRecentMedicationRequest request) {
		dietService.recordRecentMedication(userId, request.itemSeq(), request.dosage());
		return Map.of("message", "recorded");
	}

	@DeleteMapping("/{userId}/recent-medications/{id}")
	public Map<String, String> deleteRecentMedication(@PathVariable Long userId, @PathVariable Long id) {
		dietService.deleteRecentMedication(userId, id);
		return Map.of("message", "deleted");
	}

	@GetMapping("/{userId}/medication-records")
	public List<DietMedicationRecordDay> getMedicationRecords(
		@PathVariable Long userId,
		@RequestParam int year,
		@RequestParam int month
	) {
		return dietService.getDirectMedicationRecords(userId, year, month);
	}

	@PostMapping("/{userId}/foods")
	public DietResponse addFood(@PathVariable Long userId, @RequestBody AddDietFoodRequest request) {
		return dietService.addFood(userId, request);
	}

	@PutMapping("/{userId}/foods/{entryId}")
	public DietResponse updateFood(
		@PathVariable Long userId,
		@PathVariable String entryId,
		@RequestBody UpdateDietFoodRequest request
	) {
		return dietService.updateFood(userId, entryId, request);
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

	@PutMapping("/{userId}/medications/{entryId}")
	public DietResponse updateMedication(
		@PathVariable Long userId,
		@PathVariable String entryId,
		@RequestBody UpdateDietMedicationRequest request
	) {
		return dietService.updateMedication(userId, entryId, request);
	}

	@PutMapping("/{userId}/scheduled-medication-status")
	public DietResponse updateScheduledMedicationStatus(
		@PathVariable Long userId,
		@RequestBody UpdateScheduledMedicationStatusRequest request
	) {
		return dietService.updateScheduledMedicationStatus(userId, request);
	}

	@DeleteMapping("/{userId}/medications/{entryId}")
	public DietResponse deleteMedication(
		@PathVariable Long userId,
		@PathVariable String entryId,
		@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
	) {
		return dietService.deleteMedication(userId, date, entryId);
	}

	@PostMapping("/{userId}/medications/sync")
	public DietResponse syncUserMedications(
		@PathVariable Long userId,
		@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
	) {
		return dietService.syncUserMedications(userId, date);
	}

	@PostMapping("/{userId}/foods/sync")
	public DietResponse syncUserFoods(
		@PathVariable Long userId,
		@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
	) {
		return dietService.syncUserFoods(userId, date);
	}

	@GetMapping("/{userId}/context")
	public Map<String, String> getContext(
		@PathVariable Long userId,
		@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
	) {
		return Map.of("context", dietService.buildContext(userId, date));
	}
}
