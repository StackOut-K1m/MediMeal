package com.medimeal.backend.domain.notification.dto;

import java.time.LocalTime;

public record NotificationSettingsRow(Long userId, LocalTime morningTime, LocalTime lunchTime, LocalTime snackTime,
		LocalTime dinnerTime, LocalTime bedtimeTime, int retentionDays) {
}
