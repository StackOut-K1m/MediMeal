package com.medimeal.backend.domain.notification.controller;

import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.medimeal.backend.domain.notification.dto.NotificationResponse;
import com.medimeal.backend.domain.notification.dto.NotificationSettingsRequest;
import com.medimeal.backend.domain.notification.dto.NotificationSettingsResponse;
import com.medimeal.backend.domain.notification.service.NotificationService;

@RestController
@RequestMapping("/api/users/{userId}/notifications")
public class NotificationController {

	private final NotificationService notificationService;

	public NotificationController(NotificationService notificationService) {
		this.notificationService = notificationService;
	}

	@GetMapping
	public NotificationResponse getNotifications(@PathVariable Long userId) {
		return notificationService.getNotifications(userId);
	}

	@GetMapping("/settings")
	public NotificationSettingsResponse getSettings(@PathVariable Long userId) {
		return notificationService.getSettings(userId);
	}

	@PutMapping("/settings")
	public NotificationSettingsResponse updateSettings(@PathVariable Long userId,
			@RequestBody NotificationSettingsRequest request) {
		return notificationService.updateSettings(userId, request);
	}

	@PutMapping("/{notificationId}/read")
	public Map<String, String> markRead(@PathVariable Long userId, @PathVariable Long notificationId) {
		notificationService.markRead(userId, notificationId);
		return Map.of("message", "read");
	}

	@PutMapping("/read-all")
	public Map<String, String> markAllRead(@PathVariable Long userId) {
		notificationService.markAllRead(userId);
		return Map.of("message", "all read");
	}

	@DeleteMapping("/read")
	public Map<String, String> deleteRead(@PathVariable Long userId) {
		notificationService.deleteRead(userId);
		return Map.of("message", "read notifications deleted");
	}
}
