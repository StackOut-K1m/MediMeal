package com.medimeal.backend.domain.notification.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record NotificationItem(Long id, String type, String title, String message, String targetUrl,
		LocalDate scheduleDate, String scheduleSlot, boolean read, LocalDateTime createdAt) {
}
