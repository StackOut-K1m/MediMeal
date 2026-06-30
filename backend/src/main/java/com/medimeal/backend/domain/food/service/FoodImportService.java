package com.medimeal.backend.domain.food.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.medimeal.backend.domain.food.dao.FoodDao;
import com.medimeal.backend.domain.food.dto.FoodApiResponse;
import com.medimeal.backend.domain.food.dto.FoodSnapshot;
import com.medimeal.backend.domain.admin.dto.ImportResult;

@Service
public class FoodImportService {

	private static final int DEFAULT_SIZE = 100;
	private static final int MAX_SIZE = 500;

	private final FoodApiClient foodApiClient;
	private final FoodDao foodDao;

	public FoodImportService(FoodApiClient foodApiClient, FoodDao foodDao) {
		this.foodApiClient = foodApiClient;
		this.foodDao = foodDao;
	}

	public ImportResult importAll(Integer requestedSize) {
		int size = normalizeSize(requestedSize);
		int page = 1;
		int totalCount = 0;
		int imported = 0;
		int pages = 0;

		while (true) {
			FoodApiResponse response = foodApiClient.fetchPage(page, size);
			if (response == null || response.body() == null) {
				break;
			}

			if (totalCount == 0) {
				totalCount = response.body().totalCount();
			}

			List<FoodSnapshot> items = foodApiClient.extractItems(response);
			if (items.isEmpty()) {
				break;
			}

			for (FoodSnapshot item : items) {
				if (item.getFoodCd() != null && !item.getFoodCd().isBlank() && item.getFoodNmKr() != null
						&& !item.getFoodNmKr().isBlank()) {
					foodDao.upsertSnapshot(item);
					imported++;
				}
			}

			pages++;
			if (page * size >= totalCount) {
				break;
			}
			page++;
		}

		return new ImportResult("foods", totalCount, imported, pages);
	}

	private int normalizeSize(Integer size) {
		if (size == null || size <= 0) {
			return DEFAULT_SIZE;
		}

		return Math.min(size, MAX_SIZE);
	}
}
