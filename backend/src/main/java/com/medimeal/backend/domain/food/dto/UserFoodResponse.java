package com.medimeal.backend.domain.food.dto;

import java.util.List;

public record UserFoodResponse(Long userId, List<UserFoodItem> items) {
}
