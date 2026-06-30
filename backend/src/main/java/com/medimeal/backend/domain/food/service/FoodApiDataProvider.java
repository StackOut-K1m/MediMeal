package com.medimeal.backend.domain.food.service;

import java.util.List;

import org.springframework.dao.DataAccessException;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;

import com.medimeal.backend.domain.food.dto.FoodDetailResponse;
import com.medimeal.backend.domain.food.dto.FoodSearchResponse;
import com.medimeal.backend.domain.food.dto.FoodSnapshot;
import com.medimeal.backend.domain.food.dto.FoodSummaryResponse;
import com.medimeal.backend.domain.food.dao.FoodDao;

@Primary
@Service
public class FoodApiDataProvider implements FoodDataProvider {

	private final FoodApiClient foodApiClient;
	private final FoodDao foodDao;

	public FoodApiDataProvider(FoodApiClient foodApiClient, FoodDao foodDao) {
		this.foodApiClient = foodApiClient;
		this.foodDao = foodDao;
	}

	@Override
	public List<FoodSummaryResponse> search(String keyword, int offset, int size) {
		int page = offset / size + 1;
		return foodApiClient.searchByFoodName(keyword, page, size).items();
	}

	@Override
	public int count(String keyword) {
		return foodApiClient.searchByFoodName(keyword, 1, 1).totalCount();
	}

	@Override
	public FoodDetailResponse getDetail(Long foodId) {
		return null;
	}

	public FoodSearchResponse searchResponse(String keyword, int page, int size) {
		return foodApiClient.searchByFoodName(keyword, page, size);
	}

	public FoodDetailResponse getDetailByFoodCode(String foodCd) {
		FoodSnapshot snapshot = foodApiClient.findByFoodCode(foodCd);
		if (snapshot == null) {
			return null;
		}

		try {
			foodDao.upsertSnapshot(snapshot);
		} catch (DataAccessException ignored) {
			// The food API can still be used before the optional snapshot table is
			// initialized.
		}
		return snapshot.toDetailResponse();
	}
}
