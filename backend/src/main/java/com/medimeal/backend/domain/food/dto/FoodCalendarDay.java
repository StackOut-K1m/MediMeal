package com.medimeal.backend.domain.food.dto;

import java.time.LocalDate;
import java.util.List;

public record FoodCalendarDay(LocalDate date, List<ScheduledFoodItem> foods) {
}
