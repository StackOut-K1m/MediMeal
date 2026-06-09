package com.medimeal.backend.domain.food.dao;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.medimeal.backend.domain.food.dto.FoodDetailData;
import com.medimeal.backend.domain.food.dto.FoodSnapshot;
import com.medimeal.backend.domain.food.dto.FoodSummaryResponse;

@Mapper
public interface FoodDao {

	List<FoodSummaryResponse> searchFoods(
		@Param("keyword") String keyword,
		@Param("offset") int offset,
		@Param("size") int size
	);

	int countFoods(@Param("keyword") String keyword);

	FoodDetailData findFoodById(@Param("foodId") Long foodId);

	void upsertSnapshot(FoodSnapshot food);

	FoodDetailData findFoodByFoodCode(@Param("foodCd") String foodCd);
}
