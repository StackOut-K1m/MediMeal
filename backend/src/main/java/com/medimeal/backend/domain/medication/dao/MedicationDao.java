package com.medimeal.backend.domain.medication.dao;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.medimeal.backend.domain.medication.dto.MedicationSnapshot;
import com.medimeal.backend.domain.medication.dto.UserMedicationItem;

@Mapper
public interface MedicationDao {

	void upsertSnapshot(MedicationSnapshot medication);

	MedicationSnapshot findSnapshotByItemSeq(@Param("itemSeq") String itemSeq);

	List<MedicationSnapshot> searchSnapshots(@Param("itemName") String itemName, @Param("offset") int offset,
		@Param("size") int size);

	int countSnapshots(@Param("itemName") String itemName);

	void insertUserMedication(@Param("userId") Long userId, @Param("medicationId") Long medicationId);

	List<UserMedicationItem> findUserMedications(@Param("userId") Long userId);

	void deleteUserMedication(@Param("userId") Long userId, @Param("userMedicationId") Long userMedicationId);
}
