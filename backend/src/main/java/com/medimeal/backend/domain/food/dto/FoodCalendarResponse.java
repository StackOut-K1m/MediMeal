package com.medimeal.backend.domain.food.dto;

import java.util.List;

public record FoodCalendarResponse(int year, int month, List<FoodCalendarDay> days) {
}
