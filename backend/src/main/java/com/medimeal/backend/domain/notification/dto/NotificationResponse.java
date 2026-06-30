package com.medimeal.backend.domain.notification.dto;

import java.util.List;

public record NotificationResponse(List<NotificationItem> items, long unreadCount) {
}
