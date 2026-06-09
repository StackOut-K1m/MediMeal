package com.medimeal.backend.domain.medication.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.medimeal.backend.domain.medication.dao.MedicationDao;
import com.medimeal.backend.domain.medication.dto.MedicationSearchResponse;
import com.medimeal.backend.domain.medication.dto.MedicationSnapshot;
import com.medimeal.backend.domain.medication.dto.UserMedicationResponse;

@Service
public class MedicationService {

	private static final int DEFAULT_PAGE = 1;
	private static final int DEFAULT_SIZE = 10;
	private static final int MAX_SIZE = 100;
	private static final String SOURCE = "DRB_EASY_DRUG_INFO";

	private final MedicationApiClient medicationApiClient;
	private final MedicationDao medicationDao;

	public MedicationService(MedicationApiClient medicationApiClient, MedicationDao medicationDao) {
		this.medicationApiClient = medicationApiClient;
		this.medicationDao = medicationDao;
	}

	public MedicationSearchResponse searchByItemName(String itemName, int page, int size) {
		String normalizedItemName = requireText(itemName, "itemName");
		int normalizedPage = normalizePage(page);
		int normalizedSize = normalizeSize(size);
		int offset = (normalizedPage - 1) * normalizedSize;
		return new MedicationSearchResponse(
			medicationDao.searchSnapshots(normalizedItemName, offset, normalizedSize),
			normalizedPage,
			normalizedSize,
			medicationDao.countSnapshots(normalizedItemName)
		);
	}

	public MedicationSnapshot getDetail(String itemSeq) {
		String normalizedItemSeq = requireText(itemSeq, "itemSeq");
		MedicationSnapshot snapshot = medicationDao.findSnapshotByItemSeq(normalizedItemSeq);
		if (snapshot != null) {
			return snapshot;
		}

		return medicationApiClient.findByItemSeq(normalizedItemSeq);
	}

	public UserMedicationResponse getUserMedications(Long userId) {
		requireUserId(userId);
		return new UserMedicationResponse(userId, medicationDao.findUserMedications(userId));
	}

	@Transactional
	public MedicationSnapshot registerUserMedication(Long userId, MedicationSnapshot medication) {
		requireUserId(userId);
		validateMedication(medication);
		medication.setSource(SOURCE);

		medicationDao.upsertSnapshot(medication);
		MedicationSnapshot saved = medicationDao.findSnapshotByItemSeq(medication.getItemSeq());
		medicationDao.insertUserMedication(userId, saved.getId());
		return saved;
	}

	public void deleteUserMedication(Long userId, Long userMedicationId) {
		requireUserId(userId);
		if (userMedicationId == null || userMedicationId <= 0) {
			throw new IllegalArgumentException("userMedicationId is required.");
		}

		medicationDao.deleteUserMedication(userId, userMedicationId);
	}

	private void validateMedication(MedicationSnapshot medication) {
		if (medication == null) {
			throw new IllegalArgumentException("medication is required.");
		}

		requireText(medication.getItemSeq(), "itemSeq");
		requireText(medication.getItemName(), "itemName");
	}

	private void requireUserId(Long userId) {
		if (userId == null || userId <= 0) {
			throw new IllegalArgumentException("userId is required.");
		}
	}

	private String requireText(String value, String name) {
		if (value == null || value.isBlank()) {
			throw new IllegalArgumentException(name + " is required.");
		}

		return value.trim();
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
