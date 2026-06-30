package com.medimeal.backend.domain.medication.dao;

import java.time.LocalDate;
import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.medimeal.backend.domain.medication.dto.MedicationSnapshot;
import com.medimeal.backend.domain.medication.dto.UserMedicationRow;

@Mapper
public interface MedicationDao {

	void upsertSnapshot(MedicationSnapshot medication);

	MedicationSnapshot findSnapshotByItemSeq(@Param("itemSeq") String itemSeq);

	List<MedicationSnapshot> searchSnapshots(@Param("itemName") String itemName, @Param("offset") int offset,
			@Param("size") int size);

	int countSnapshots(@Param("itemName") String itemName);

	void insertUserMedication(@Param("userId") Long userId, @Param("medicationId") Long medicationId,
			@Param("dosage") String dosage, @Param("doseTime") String doseTime, @Param("memo") String memo,
			@Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate,
			@Param("intervalDays") Integer intervalDays, @Param("doseTimesJson") String doseTimesJson,
			@Param("favorite") Boolean favorite);

	List<UserMedicationRow> findUserMedications(@Param("userId") Long userId);

	List<UserMedicationRow> findScheduleCandidates(@Param("userId") Long userId,
			@Param("monthStart") LocalDate monthStart, @Param("monthEnd") LocalDate monthEnd);

	void updateMedicationSchedule(@Param("userId") Long userId, @Param("userMedicationId") Long userMedicationId,
			@Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate,
			@Param("intervalDays") Integer intervalDays, @Param("doseTimesJson") String doseTimesJson,
			@Param("dosage") String dosage, @Param("memo") String memo);

	void clearMedicationSchedule(@Param("userId") Long userId, @Param("userMedicationId") Long userMedicationId);

	void clearUserMedicationFavorite(@Param("userId") Long userId, @Param("userMedicationId") Long userMedicationId);

	void deleteUserMedicationIfUnused(@Param("userId") Long userId, @Param("userMedicationId") Long userMedicationId);
}
