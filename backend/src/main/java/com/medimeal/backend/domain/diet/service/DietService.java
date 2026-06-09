package com.medimeal.backend.domain.diet.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.medimeal.backend.domain.diet.client.DietFoodClient;
import com.medimeal.backend.domain.diet.client.DietMedicationClient;
import com.medimeal.backend.domain.diet.client.DietUserClient;
import com.medimeal.backend.domain.diet.dao.DietDao;
import com.medimeal.backend.domain.diet.dto.AddDietFoodRequest;
import com.medimeal.backend.domain.diet.dto.AddDietMedicationRequest;
import com.medimeal.backend.domain.diet.dto.DietJsonEntry;
import com.medimeal.backend.domain.diet.dto.DietResponse;
import com.medimeal.backend.domain.diet.dto.DietRow;

@Service
public class DietService {

	private static final String FOOD_SOURCE = "food";
	private static final String MEDICATION_SOURCE = "medication";
	private static final String AUTO_MEDICATION_TIME = "daily";
	private static final Set<String> MEAL_TYPES = Set.of("BREAKFAST", "LUNCH", "DINNER", "SNACK");

	private final DietDao dietDao;
	private final DietJsonService dietJsonService;
	private final DietContextBuilder dietContextBuilder;
	private final DietFoodClient dietFoodClient;
	private final DietMedicationClient dietMedicationClient;
	private final DietUserClient dietUserClient;

	public DietService(
		DietDao dietDao,
		DietJsonService dietJsonService,
		DietContextBuilder dietContextBuilder,
		DietFoodClient dietFoodClient,
		DietMedicationClient dietMedicationClient,
		DietUserClient dietUserClient
	) {
		this.dietDao = dietDao;
		this.dietJsonService = dietJsonService;
		this.dietContextBuilder = dietContextBuilder;
		this.dietFoodClient = dietFoodClient;
		this.dietMedicationClient = dietMedicationClient;
		this.dietUserClient = dietUserClient;
	}

	@Transactional
	public DietResponse getDiet(Long userId, LocalDate date) {
		DietRow row = getOrCreateRow(userId, date);
		return toResponse(row);
	}

	@Transactional
	public DietResponse addFood(Long userId, AddDietFoodRequest request) {
		requireUserId(userId);
		LocalDate date = requireDate(request.date());
		if (request.foodId() == null || request.foodId() <= 0) {
			throw new IllegalArgumentException("foodId is required.");
		}
		String mealType = requireMealType(request.time());
		double quantity = normalizeQuantity(request.quantity());

		DietRow row = getOrCreateRow(userId, date);
		List<DietJsonEntry> foods = new ArrayList<>(dietJsonService.readEntries(row.getConsumedFoods()));
		Map<String, Object> foodData = new LinkedHashMap<>(dietFoodClient.getFoodData(request.foodId()));
		foodData.put("entryId", UUID.randomUUID().toString());
		foodData.put("quantity", quantity);
		foods.add(new DietJsonEntry(mealType, FOOD_SOURCE, foodData));
		dietDao.updateFoods(row.getId(), dietJsonService.writeEntries(foods));
		return getDiet(userId, date);
	}

	@Transactional
	public DietResponse deleteFood(Long userId, LocalDate date, String entryId) {
		requireUserId(userId);
		LocalDate dietDate = requireDate(date);
		String targetId = requireText(entryId, "entryId");

		DietRow row = getOrCreateRow(userId, dietDate);
		List<DietJsonEntry> foods = new ArrayList<>(dietJsonService.readEntries(row.getConsumedFoods()));
		foods.removeIf(entry -> entry.data() != null && targetId.equals(entry.data().get("entryId")));
		dietDao.updateFoods(row.getId(), dietJsonService.writeEntries(foods));
		return getDiet(userId, dietDate);
	}

	@Transactional
	public DietResponse addMedication(Long userId, AddDietMedicationRequest request) {
		requireUserId(userId);
		LocalDate date = requireDate(request.date());
		String itemSeq = requireText(request.itemSeq(), "itemSeq");

		DietRow row = getOrCreateRow(userId, date);
		List<DietJsonEntry> medications = new ArrayList<>(dietJsonService.readEntries(row.getCurrentMedications()));
		medications.add(new DietJsonEntry(normalizeTime(request.time()), MEDICATION_SOURCE, dietMedicationClient.getMedicationData(itemSeq)));
		dietDao.updateMedications(row.getId(), dietJsonService.writeEntries(medications));
		return getDiet(userId, date);
	}

	@Transactional
	public DietResponse syncUserMedications(Long userId, LocalDate date) {
		requireUserId(userId);
		LocalDate dietDate = requireDate(date);

		DietRow row = getOrCreateRow(userId, dietDate);
		List<DietJsonEntry> medications = new ArrayList<>(dietJsonService.readEntries(row.getCurrentMedications()));
		for (Map<String, Object> medication : dietMedicationClient.getUserMedicationData(userId)) {
			medications.add(new DietJsonEntry(AUTO_MEDICATION_TIME, MEDICATION_SOURCE, medication));
		}
		dietDao.updateMedications(row.getId(), dietJsonService.writeEntries(medications));
		return getDiet(userId, dietDate);
	}

	@Transactional
	public String buildContext(Long userId, LocalDate date) {
		DietResponse diet = getDiet(userId, date);
		Map<String, Object> userProfile = dietUserClient.getUserProfile(userId);
		return dietContextBuilder.build(userProfile, diet);
	}

	private DietRow getOrCreateRow(Long userId, LocalDate date) {
		requireUserId(userId);
		LocalDate dietDate = requireDate(date);
		dietDao.insertEmpty(userId, dietDate);
		return dietDao.findByUserIdAndDate(userId, dietDate);
	}

	private DietResponse toResponse(DietRow row) {
		return new DietResponse(
			row.getId(),
			row.getUserId(),
			row.getDietDate(),
			dietJsonService.readEntries(row.getConsumedFoods()),
			dietJsonService.readEntries(row.getCurrentMedications())
		);
	}

	private void requireUserId(Long userId) {
		if (userId == null || userId <= 0) {
			throw new IllegalArgumentException("userId is required.");
		}
	}

	private LocalDate requireDate(LocalDate date) {
		if (date == null) {
			throw new IllegalArgumentException("date is required.");
		}

		return date;
	}

	private String requireText(String value, String name) {
		if (value == null || value.isBlank()) {
			throw new IllegalArgumentException(name + " is required.");
		}

		return value.trim();
	}

	private String normalizeTime(String time) {
		return time == null || time.isBlank() ? "" : time.trim();
	}

	private String requireMealType(String mealType) {
		String normalized = requireText(mealType, "mealType");
		if (!MEAL_TYPES.contains(normalized)) {
			throw new IllegalArgumentException("mealType must be one of " + MEAL_TYPES + ".");
		}

		return normalized;
	}

	private double normalizeQuantity(Double quantity) {
		if (quantity == null || quantity <= 0) {
			return 1.0;
		}

		return quantity;
	}
}
