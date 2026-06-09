package com.medimeal.backend.domain.food.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.medimeal.backend.domain.food.dto.FoodDetailData;
import com.medimeal.backend.domain.food.dto.FoodDetailResponse;
import com.medimeal.backend.domain.food.dto.FoodSummaryResponse;
import com.medimeal.backend.domain.food.dao.FoodDao;

@Service
public class DatabaseFoodDataProvider implements FoodDataProvider {

	private final FoodDao foodDao;

	public DatabaseFoodDataProvider(FoodDao foodDao) {
		this.foodDao = foodDao;
	}

	@Override
	public List<FoodSummaryResponse> search(String keyword, int offset, int size) {
		return foodDao.searchFoods(keyword, offset, size);
	}

	@Override
	public int count(String keyword) {
		return foodDao.countFoods(keyword);
	}

	@Override
	public FoodDetailResponse getDetail(Long foodId) {
		FoodDetailData data = foodDao.findFoodById(foodId);
		return data == null ? null : data.toResponse();
	}

	public FoodDetailResponse getDetailByFoodCode(String foodCd) {
		FoodDetailData data = foodDao.findFoodByFoodCode(foodCd);
		return data == null ? null : data.toResponse();
	}
}
