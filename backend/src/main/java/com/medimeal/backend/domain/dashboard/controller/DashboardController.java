package com.medimeal.backend.domain.dashboard.controller;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.medimeal.backend.domain.dashboard.dto.DashboardResponse;
import com.medimeal.backend.domain.dashboard.service.DashboardService;

@RestController
@RequestMapping("/api/users/{userId}/dashboard")
public class DashboardController {
	private final DashboardService dashboardService;

	public DashboardController(DashboardService dashboardService) {
		this.dashboardService = dashboardService;
	}

	@GetMapping
	public DashboardResponse getDashboard(@PathVariable Long userId,
		@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
		return dashboardService.getDashboard(userId, date == null ? LocalDate.now() : date);
	}

	@PostMapping("/ai-advice")
	public DashboardResponse.Advice generateAiAdvice(@PathVariable Long userId,
		@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
		return dashboardService.generateAiAdvice(userId, date == null ? LocalDate.now() : date);
	}
}
