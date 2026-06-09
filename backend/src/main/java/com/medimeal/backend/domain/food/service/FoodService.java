package com.medimeal.backend.domain.food.service;

import org.springframework.stereotype.Service;

import com.medimeal.backend.domain.food.dto.FoodDetailResponse;
import com.medimeal.backend.domain.food.dto.FoodSearchResponse;

@Service
public class FoodService {

	private static final int DEFAULT_PAGE = 1;
	private static final int DEFAULT_SIZE = 20;
	private static final int MAX_SIZE = 100;

	private final DatabaseFoodDataProvider databaseFoodDataProvider;
	private final FoodApiDataProvider foodApiDataProvider;

	public FoodService(DatabaseFoodDataProvider databaseFoodDataProvider, FoodApiDataProvider foodApiDataProvider) {
		this.databaseFoodDataProvider = databaseFoodDataProvider;
		this.foodApiDataProvider = foodApiDataProvider;
	}

	public FoodSearchResponse search(String keyword, int page, int size) {
		String normalizedKeyword = normalizeKeyword(keyword);
		int normalizedPage = normalizePage(page);
		int normalizedSize = normalizeSize(size);
		int offset = (normalizedPage - 1) * normalizedSize;
		return new FoodSearchResponse(
			databaseFoodDataProvider.search(normalizedKeyword, offset, normalizedSize),
			normalizedPage,
			normalizedSize,
			databaseFoodDataProvider.count(normalizedKeyword)
		);
	}

	public FoodDetailResponse getDetail(Long foodId) {
		if (foodId == null || foodId <= 0) {
			throw new IllegalArgumentException("foodId must be positive.");
		}

		FoodDetailResponse detail = databaseFoodDataProvider.getDetail(foodId);
		if (detail == null) {
			throw new IllegalArgumentException("food not found.");
		}

		return detail;
	}

	public FoodDetailResponse getDetailByFoodCode(String foodCd) {
		String normalizedFoodCd = normalizeKeyword(foodCd);
		FoodDetailResponse detail = databaseFoodDataProvider.getDetailByFoodCode(normalizedFoodCd);
		if (detail == null) {
			detail = foodApiDataProvider.getDetailByFoodCode(normalizedFoodCd);
		}
		if (detail == null) {
			throw new IllegalArgumentException("food not found.");
		}

		return detail;
	}

	private String normalizeKeyword(String keyword) {
		if (keyword == null || keyword.isBlank()) {
			throw new IllegalArgumentException("keyword is required.");
		}

		return keyword.trim();
	}

	private int normalizePage(int page) {
		return page > 0 ? page : DEFAULT_PAGE;
	}

	private int normalizeSize(int size) {
		if (size <= 0) {
			return DEFAULT_SIZE;
		}

		return Math.min(size, MAX_SIZE);
	}
}
