package com.medimeal.backend.domain.admin.controller;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.medimeal.backend.domain.admin.dto.ImportResult;
import com.medimeal.backend.domain.food.service.FoodImportService;
import com.medimeal.backend.domain.medication.service.MedicationImportService;

@RestController
@RequestMapping("/api/admin/import")
public class AdminImportController {

	private final FoodImportService foodImportService;
	private final MedicationImportService medicationImportService;

	public AdminImportController(FoodImportService foodImportService, MedicationImportService medicationImportService) {
		this.foodImportService = foodImportService;
		this.medicationImportService = medicationImportService;
	}

	@PostMapping("/foods")
	public ImportResult importFoods(@RequestParam(required = false) Integer size) {
		return foodImportService.importAll(size);
	}

	@PostMapping("/medications")
	public ImportResult importMedications(@RequestParam(required = false) Integer size) {
		return medicationImportService.importAll(size);
	}
}
