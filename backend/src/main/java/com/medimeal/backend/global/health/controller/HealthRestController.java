package com.medimeal.backend.global.health.controller;

import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.medimeal.backend.global.health.service.HealthService;

@RestController
@RequestMapping("/api")
public class HealthRestController {

	private final HealthService healthService;

	public HealthRestController(HealthService healthService) {
		this.healthService = healthService;
	}

	@GetMapping("/health")
	public Map<String, String> health() {
		return healthService.check();
	}
}
