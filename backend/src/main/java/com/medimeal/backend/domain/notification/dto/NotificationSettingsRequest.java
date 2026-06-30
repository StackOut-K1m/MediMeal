package com.medimeal.backend.domain.notification.dto;

public record NotificationSettingsRequest(String morningTime, String lunchTime, String snackTime, String dinnerTime,
		String bedtimeTime, Integer retentionDays) {
}
