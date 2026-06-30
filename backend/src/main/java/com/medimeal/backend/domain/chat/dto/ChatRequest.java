package com.medimeal.backend.domain.chat.dto;

import java.time.LocalDate;

public record ChatRequest(Long userId, LocalDate date, String message) {
}
