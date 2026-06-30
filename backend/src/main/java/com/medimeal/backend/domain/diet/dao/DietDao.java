package com.medimeal.backend.domain.diet.dao;

import java.time.LocalDate;
import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.medimeal.backend.domain.diet.dto.DietRow;
import com.medimeal.backend.domain.diet.dto.RecentFoodItem;
import com.medimeal.backend.domain.diet.dto.RecentMedicationItem;

@Mapper
public interface DietDao {

	// 최근 사용 식품/약 (DB 저장, X 시 영구 삭제)
	void upsertRecentFood(@Param("userId") Long userId, @Param("foodId") Long foodId,
		@Param("amount") Double amount, @Param("amountUnit") String amountUnit);

	List<RecentFoodItem> findRecentFoods(@Param("userId") Long userId, @Param("limit") int limit);

	// 같은 음식이라도 수량별로 행이 다르므로 행 id 로 삭제한다.
	void deleteRecentFood(@Param("userId") Long userId, @Param("id") Long id);

	void upsertRecentMedication(@Param("userId") Long userId, @Param("itemSeq") String itemSeq,
		@Param("dosage") String dosage);

	List<RecentMedicationItem> findRecentMedications(@Param("userId") Long userId, @Param("limit") int limit);

	void deleteRecentMedication(@Param("userId") Long userId, @Param("id") Long id);

	void insertEmpty(@Param("userId") Long userId, @Param("dietDate") LocalDate dietDate);

	DietRow findByUserIdAndDate(@Param("userId") Long userId, @Param("dietDate") LocalDate dietDate);

	DietRow findByUserIdAndDateForUpdate(@Param("userId") Long userId, @Param("dietDate") LocalDate dietDate);

	List<DietRow> findRecentByUserId(@Param("userId") Long userId, @Param("limit") int limit);

	List<DietRow> findByUserIdAndDateRange(
		@Param("userId") Long userId,
		@Param("start") LocalDate start,
		@Param("end") LocalDate end
	);

	void updateFoods(@Param("id") Long id, @Param("consumedFoods") String consumedFoods);

	void updateMedications(@Param("id") Long id, @Param("currentMedications") String currentMedications);
}
