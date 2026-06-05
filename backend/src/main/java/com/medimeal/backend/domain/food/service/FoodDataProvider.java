package com.medimeal.backend.domain.food.service;

import java.util.List;

import com.medimeal.backend.domain.food.dto.FoodDetailResponse;
import com.medimeal.backend.domain.food.dto.FoodSummaryResponse;

public interface FoodDataProvider {

	List<FoodSummaryResponse> search(String keyword, int offset, int size);

	int count(String keyword);

	FoodDetailResponse getDetail(Long foodId);
}
