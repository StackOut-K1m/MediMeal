package com.medimeal.backend.domain.notification.dto;

public record NotificationSettingsResponse(String morningTime, String lunchTime, String snackTime, String dinnerTime,
		String bedtimeTime, int retentionDays) {
}
