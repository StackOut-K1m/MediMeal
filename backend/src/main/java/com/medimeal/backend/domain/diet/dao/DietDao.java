package com.medimeal.backend.domain.diet.dao;

import java.time.LocalDate;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.medimeal.backend.domain.diet.dto.DietRow;

@Mapper
public interface DietDao {

	void insertEmpty(@Param("userId") Long userId, @Param("dietDate") LocalDate dietDate);

	DietRow findByUserIdAndDate(@Param("userId") Long userId, @Param("dietDate") LocalDate dietDate);

	void updateFoods(@Param("id") Long id, @Param("consumedFoods") String consumedFoods);

	void updateMedications(@Param("id") Long id, @Param("currentMedications") String currentMedications);
}
