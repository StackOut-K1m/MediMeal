package com.medimeal.backend.domain.medication.controller;

import java.util.Map;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.medimeal.backend.domain.medication.dto.MedicationSearchResponse;
import com.medimeal.backend.domain.medication.dto.MedicationSnapshot;
import com.medimeal.backend.domain.medication.dto.UserMedicationResponse;
import com.medimeal.backend.domain.medication.service.MedicationService;

@RestController
@RequestMapping("/api")
public class MedicationController {

	private final MedicationService medicationService;

	public MedicationController(MedicationService medicationService) {
		this.medicationService = medicationService;
	}

	@GetMapping("/medications/search")
	public MedicationSearchResponse search(
		@RequestParam String itemName,
		@RequestParam(defaultValue = "1") int page,
		@RequestParam(defaultValue = "10") int size
	) {
		return medicationService.searchByItemName(itemName, page, size);
	}

	@GetMapping("/medications/{itemSeq}")
	public MedicationSnapshot getDetail(@PathVariable String itemSeq) {
		return medicationService.getDetail(itemSeq);
	}

	@GetMapping("/users/{userId}/medications")
	public UserMedicationResponse getUserMedications(@PathVariable Long userId) {
		return medicationService.getUserMedications(userId);
	}

	@PostMapping("/users/{userId}/medications")
	public MedicationSnapshot registerUserMedication(
		@PathVariable Long userId,
		@RequestBody MedicationSnapshot medication
	) {
		return medicationService.registerUserMedication(userId, medication);
	}

	@DeleteMapping("/users/{userId}/medications/{userMedicationId}")
	public Map<String, String> deleteUserMedication(
		@PathVariable Long userId,
		@PathVariable Long userMedicationId
	) {
		medicationService.deleteUserMedication(userId, userMedicationId);
		return Map.of("message", "deleted");
	}
}
