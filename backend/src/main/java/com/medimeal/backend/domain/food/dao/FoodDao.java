package com.medimeal.backend.domain.food.dao;

import java.time.LocalDate;
import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.medimeal.backend.domain.food.dto.FoodDetailData;
import com.medimeal.backend.domain.food.dto.FoodSnapshot;
import com.medimeal.backend.domain.food.dto.FoodSummaryResponse;
import com.medimeal.backend.domain.food.dto.UserFoodRow;

@Mapper
public interface FoodDao {

	List<FoodSummaryResponse> searchFoods(@Param("keyword") String keyword,
			@Param("normalizedKeyword") String normalizedKeyword, @Param("ftKeyword") String ftKeyword,
			@Param("offset") int offset, @Param("size") int size);

	int countFoods(@Param("keyword") String keyword, @Param("normalizedKeyword") String normalizedKeyword,
			@Param("ftKeyword") String ftKeyword);

	FoodDetailData findFoodById(@Param("foodId") Long foodId);

	void upsertSnapshot(FoodSnapshot food);

	FoodDetailData findFoodByFoodCode(@Param("foodCd") String foodCd);

	void insertUserFood(@Param("userId") Long userId, @Param("foodId") Long foodId, @Param("memo") String memo,
			@Param("quantity") String quantity, @Param("amount") Double amount, @Param("amountUnit") String amountUnit,
			@Param("favorite") Boolean favorite, @Param("startDate") LocalDate startDate,
			@Param("endDate") LocalDate endDate, @Param("intervalDays") Integer intervalDays,
			@Param("mealTimesJson") String mealTimesJson);

	List<UserFoodRow> findUserFoods(@Param("userId") Long userId);

	List<UserFoodRow> findScheduleCandidates(@Param("userId") Long userId, @Param("monthStart") LocalDate monthStart,
			@Param("monthEnd") LocalDate monthEnd);

	void updateFoodSchedule(@Param("userId") Long userId, @Param("userFoodId") Long userFoodId,
			@Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate,
			@Param("intervalDays") Integer intervalDays, @Param("mealTimesJson") String mealTimesJson,
			@Param("quantity") String quantity, @Param("amount") Double amount, @Param("amountUnit") String amountUnit,
			@Param("memo") String memo);

	void clearFoodSchedule(@Param("userId") Long userId, @Param("userFoodId") Long userFoodId);

	void clearUserFoodFavorite(@Param("userId") Long userId, @Param("userFoodId") Long userFoodId);

	void deleteUserFoodIfUnused(@Param("userId") Long userId, @Param("userFoodId") Long userFoodId);
}
