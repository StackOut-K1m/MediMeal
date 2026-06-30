package com.medimeal.backend.domain.dashboard.dto;

import java.time.LocalDate;

public record WeightRecord(LocalDate recordDate, Double weight) {
}
