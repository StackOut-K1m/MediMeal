package com.medimeal.backend.domain.medication.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.medimeal.backend.domain.admin.dto.ImportResult;
import com.medimeal.backend.domain.medication.dao.MedicationDao;
import com.medimeal.backend.domain.medication.dto.MedicationApiResponse;
import com.medimeal.backend.domain.medication.dto.MedicationSnapshot;

@Service
public class MedicationImportService {

	private static final int DEFAULT_SIZE = 100;
	private static final int MAX_SIZE = 500;
	private static final String SOURCE = "DRB_EASY_DRUG_INFO";

	private final MedicationApiClient medicationApiClient;
	private final MedicationDao medicationDao;

	public MedicationImportService(MedicationApiClient medicationApiClient, MedicationDao medicationDao) {
		this.medicationApiClient = medicationApiClient;
		this.medicationDao = medicationDao;
	}

	public ImportResult importAll(Integer requestedSize) {
		int size = normalizeSize(requestedSize);
		int page = 1;
		int totalCount = 0;
		int imported = 0;
		int pages = 0;

		while (true) {
			MedicationApiResponse response = medicationApiClient.fetchPage(page, size);
			if (response == null || response.body() == null) {
				break;
			}

			if (totalCount == 0) {
				totalCount = response.body().totalCount();
			}

			List<MedicationSnapshot> items = medicationApiClient.extractItems(response);
			if (items.isEmpty()) {
				break;
			}

			for (MedicationSnapshot item : items) {
				if (item.getItemSeq() != null && !item.getItemSeq().isBlank() && item.getItemName() != null
						&& !item.getItemName().isBlank()) {
					item.setSource(SOURCE);
					medicationDao.upsertSnapshot(item);
					imported++;
				}
			}

			pages++;
			if (page * size >= totalCount) {
				break;
			}
			page++;
		}

		return new ImportResult("medications", totalCount, imported, pages);
	}

	private int normalizeSize(Integer size) {
		if (size == null || size <= 0) {
			return DEFAULT_SIZE;
		}

		return Math.min(size, MAX_SIZE);
	}
}
