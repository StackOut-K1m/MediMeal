package com.medimeal.backend.domain.dashboard.dao;

import java.time.LocalDate;
import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.medimeal.backend.domain.dashboard.dto.DashboardAiAdviceRow;
import com.medimeal.backend.domain.dashboard.dto.PeerDietRow;
import com.medimeal.backend.domain.dashboard.dto.WeightRecord;

@Mapper
public interface DashboardDao {
	DashboardAiAdviceRow findAiAdvice(@Param("userId") Long userId, @Param("adviceDate") LocalDate adviceDate);

	void upsertAiAdvice(@Param("userId") Long userId, @Param("adviceDate") LocalDate adviceDate,
		@Param("inputHash") String inputHash, @Param("promptVersion") String promptVersion,
		@Param("modelName") String modelName, @Param("adviceJson") String adviceJson);

	List<WeightRecord> findWeightRecords(@Param("userId") Long userId,
		@Param("start") LocalDate start, @Param("end") LocalDate end);

	int countPeers(@Param("userId") Long userId, @Param("gender") String gender,
		@Param("ageBand") int ageBand, @Param("asOf") LocalDate asOf);

	List<PeerDietRow> findPeerDietRows(@Param("userId") Long userId, @Param("gender") String gender,
		@Param("ageBand") int ageBand, @Param("asOf") LocalDate asOf,
		@Param("start") LocalDate start, @Param("end") LocalDate end);
}
