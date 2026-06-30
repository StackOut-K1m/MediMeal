package com.medimeal.backend.domain.diet.service;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.medimeal.backend.domain.diet.client.DietFoodClient;
import com.medimeal.backend.domain.diet.client.DietMedicationClient;
import com.medimeal.backend.domain.diet.client.DietUserClient;
import com.medimeal.backend.domain.diet.dao.DietDao;
import com.medimeal.backend.domain.diet.dto.AddDietFoodRequest;
import com.medimeal.backend.domain.diet.dto.AddDietMedicationRequest;
import com.medimeal.backend.domain.diet.dto.DietJsonEntry;
import com.medimeal.backend.domain.diet.dto.DietMedicationRecordDay;
import com.medimeal.backend.domain.diet.dto.DietMedicationRecordItem;
import com.medimeal.backend.domain.diet.dto.DietResponse;
import com.medimeal.backend.domain.diet.dto.DietRow;
import com.medimeal.backend.domain.diet.dto.RecentFoodItem;
import com.medimeal.backend.domain.diet.dto.RecentMedicationItem;
import com.medimeal.backend.domain.diet.dto.UpdateDietFoodRequest;
import com.medimeal.backend.domain.diet.dto.UpdateDietMedicationRequest;
import com.medimeal.backend.domain.diet.dto.UpdateScheduledMedicationStatusRequest;

@Service
public class DietService {

	private static final String FOOD_SOURCE = "food";
	private static final String MEDICATION_SOURCE = "medication";
	private static final String AUTO_MEDICATION_TIME = "daily";
	private static final Set<String> MEAL_TYPES = Set.of("BREAKFAST", "LUNCH", "DINNER", "SNACK");
	private static final Set<String> AMOUNT_UNITS = Set.of("COUNT", "GRAM");
	private static final Pattern SERVINGS_PATTERN = Pattern.compile("[0-9]+(\\.[0-9]+)?");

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

	// 최근 사용 식품: DB(recent_foods)에서 최신순으로 조회한다.
	public List<RecentFoodItem> getRecentFoods(Long userId, int limit) {
		requireUserId(userId);
		int max = limit <= 0 ? 8 : limit;
		return dietDao.findRecentFoods(userId, max);
	}

	// 최근 사용 약: DB(recent_medications)에서 최신순으로 조회한다.
	public List<RecentMedicationItem> getRecentMedications(Long userId, int limit) {
		requireUserId(userId);
		int max = limit <= 0 ? 8 : limit;
		return dietDao.findRecentMedications(userId, max);
	}

	// 정기 등록 등에서 명시적으로 최근 식품/약 기록.
	public void recordRecentFood(Long userId, Long foodId, Double amount, String amountUnit) {
		requireUserId(userId);
		if (foodId == null || foodId <= 0) {
			throw new IllegalArgumentException("foodId is required.");
		}
		dietDao.upsertRecentFood(userId, foodId, amount, trimToNull(amountUnit));
	}

	public void recordRecentMedication(Long userId, String itemSeq, String dosage) {
		requireUserId(userId);
		if (trimToNull(itemSeq) == null) {
			throw new IllegalArgumentException("itemSeq is required.");
		}
		dietDao.upsertRecentMedication(userId, itemSeq, dosage == null ? "" : dosage.trim());
	}

	// 최근 목록에서 제거(X) — 행 id 기준 서버 영구 삭제.
	public void deleteRecentFood(Long userId, Long id) {
		requireUserId(userId);
		if (id == null || id <= 0) {
			throw new IllegalArgumentException("recent id is required.");
		}
		dietDao.deleteRecentFood(userId, id);
	}

	public void deleteRecentMedication(Long userId, Long id) {
		requireUserId(userId);
		if (id == null || id <= 0) {
			throw new IllegalArgumentException("recent id is required.");
		}
		dietDao.deleteRecentMedication(userId, id);
	}

	public List<DietMedicationRecordDay> getDirectMedicationRecords(Long userId, int year, int month) {
		requireUserId(userId);
		YearMonth yearMonth;
		try {
			yearMonth = YearMonth.of(year, month);
		} catch (RuntimeException e) {
			throw new IllegalArgumentException("Invalid year/month.");
		}

		List<DietRow> rows = dietDao.findByUserIdAndDateRange(userId, yearMonth.atDay(1), yearMonth.atEndOfMonth());
		List<DietMedicationRecordDay> days = new ArrayList<>();
		for (DietRow row : rows) {
			List<DietJsonEntry> entries = dietJsonService.readEntries(row.getCurrentMedications());
			List<DietMedicationRecordItem> items = new ArrayList<>();
			for (DietJsonEntry entry : entries) {
				// 자동 동기화된 정기 복용(daily)은 이미 복약 캘린더에 표시되므로 직접 기록한 복약만 모은다.
				if (entry == null || AUTO_MEDICATION_TIME.equals(entry.time())) {
					continue;
				}
				Map<String, Object> data = entry.data();
				if (data == null) {
					continue;
				}
				Object entryId = data.get("entryId");
				Object itemName = data.get("itemName");
				items.add(new DietMedicationRecordItem(
					entryId == null ? null : entryId.toString(),
					itemName == null ? "" : itemName.toString(),
					entry.time()
				));
			}
			if (!items.isEmpty()) {
				days.add(new DietMedicationRecordDay(row.getDietDate(), items));
			}
		}
		return days;
	}

	@Transactional
	public DietResponse addFood(Long userId, AddDietFoodRequest request) {
		requireUserId(userId);
		LocalDate date = requireDate(request.date());
		if (request.foodId() == null || request.foodId() <= 0) {
			throw new IllegalArgumentException("foodId is required.");
		}
		String mealType = requireMealType(request.time());
		DietRow row = getOrCreateRowForUpdate(userId, date);
		List<DietJsonEntry> foods = new ArrayList<>(dietJsonService.readEntries(row.getConsumedFoods()));
		Map<String, Object> foodData = new LinkedHashMap<>(dietFoodClient.getFoodData(request.foodId()));
		FoodAmount foodAmount = requestedFoodAmount(foodData, request.amount(), request.amountUnit(), request.quantity());
		foodData.put("entryId", UUID.randomUUID().toString());
		putFoodAmount(foodData, foodAmount);
		String memo = trimToNull(request.memo());
		if (memo != null) {
			foodData.put("memo", memo);
		}
		foods.add(new DietJsonEntry(mealType, FOOD_SOURCE, foodData));
		dietDao.updateFoods(row.getId(), dietJsonService.writeEntries(foods));
		// 최근 사용 식품으로 기록(있으면 시각·섭취량 갱신).
		dietDao.upsertRecentFood(userId, request.foodId(), foodAmount.amount(), foodAmount.unit());
		return getDiet(userId, date);
	}

	@Transactional
	public DietResponse deleteFood(Long userId, LocalDate date, String entryId) {
		requireUserId(userId);
		LocalDate dietDate = requireDate(date);
		String targetId = requireText(entryId, "entryId");

		DietRow row = getOrCreateRowForUpdate(userId, dietDate);
		List<DietJsonEntry> foods = dietJsonService.readEntries(row.getConsumedFoods());
		List<DietJsonEntry> updated = new ArrayList<>(foods.size());
		for (DietJsonEntry entry : foods) {
			if (entry.data() != null && targetId.equals(entry.data().get("entryId"))) {
				// 정기식품(자동 항목)은 그날만 삭제 유지: 삭제 표식으로 대체해 재동기화 시 다시 생기지 않게 한다.
				if (isLiveAutoFood(entry)) {
					updated.add(tombstoneFood(entry.data().get("userFoodId"), entry.time()));
				}
				continue;
			}
			updated.add(entry);
		}
		dietDao.updateFoods(row.getId(), dietJsonService.writeEntries(updated));
		return getDiet(userId, dietDate);
	}

	@Transactional
	public DietResponse updateFood(Long userId, String entryId, UpdateDietFoodRequest request) {
		requireUserId(userId);
		LocalDate date = requireDate(request.date());
		String targetId = requireText(entryId, "entryId");

		DietRow row = getOrCreateRowForUpdate(userId, date);
		List<DietJsonEntry> foods = new ArrayList<>(dietJsonService.readEntries(row.getConsumedFoods()));
		boolean found = false;
		List<DietJsonEntry> updated = new ArrayList<>(foods.size());
		for (DietJsonEntry entry : foods) {
			if (entry.data() != null && targetId.equals(entry.data().get("entryId"))) {
				Map<String, Object> data = new LinkedHashMap<>(entry.data());
				if (request.amount() != null || trimToNull(request.amountUnit()) != null) {
					putFoodAmount(data, requestedFoodAmount(data, request.amount(), request.amountUnit(), null));
				} else if (request.quantity() != null) {
					putFoodAmount(data, requestedFoodAmount(data, null, null, request.quantity()));
				}
				String memo = trimToNull(request.memo());
				if (memo != null) {
					data.put("memo", memo);
				} else {
					data.remove("memo");
				}
				String time = request.time() != null && !request.time().isBlank()
					? requireMealType(request.time())
					: entry.time();
				updated.add(new DietJsonEntry(time, entry.source(), data));
				found = true;
			} else {
				updated.add(entry);
			}
		}
		if (!found) {
			throw new IllegalArgumentException("food entry not found.");
		}
		dietDao.updateFoods(row.getId(), dietJsonService.writeEntries(updated));
		return getDiet(userId, date);
	}

	@Transactional
	public DietResponse addMedication(Long userId, AddDietMedicationRequest request) {
		requireUserId(userId);
		LocalDate date = requireDate(request.date());
		String itemSeq = requireText(request.itemSeq(), "itemSeq");

		DietRow row = getOrCreateRow(userId, date);
		List<DietJsonEntry> medications = new ArrayList<>(dietJsonService.readEntries(row.getCurrentMedications()));
		Map<String, Object> medicationData = new LinkedHashMap<>(dietMedicationClient.getMedicationData(itemSeq));
		medicationData.put("entryId", UUID.randomUUID().toString());
		String dosage = trimToNull(request.dosage());
		if (dosage != null) {
			medicationData.put("dosage", dosage);
		}
		String memo = trimToNull(request.memo());
		if (memo != null) {
			medicationData.put("memo", memo);
		}
		medications.add(new DietJsonEntry(normalizeTime(request.time()), MEDICATION_SOURCE, medicationData));
		dietDao.updateMedications(row.getId(), dietJsonService.writeEntries(medications));
		// 최근 사용 약으로 기록(복용량 다르면 별도 항목).
		dietDao.upsertRecentMedication(userId, itemSeq, dosage == null ? "" : dosage);
		return getDiet(userId, date);
	}

	@Transactional
	public DietResponse deleteMedication(Long userId, LocalDate date, String entryId) {
		requireUserId(userId);
		LocalDate dietDate = requireDate(date);
		String targetId = requireText(entryId, "entryId");

		DietRow row = getOrCreateRow(userId, dietDate);
		List<DietJsonEntry> medications = new ArrayList<>(dietJsonService.readEntries(row.getCurrentMedications()));
		medications.removeIf(entry -> entry.data() != null && targetId.equals(entry.data().get("entryId")));
		dietDao.updateMedications(row.getId(), dietJsonService.writeEntries(medications));
		return getDiet(userId, dietDate);
	}

	@Transactional
	public DietResponse updateMedication(Long userId, String entryId, UpdateDietMedicationRequest request) {
		requireUserId(userId);
		LocalDate date = requireDate(request.date());
		String targetId = requireText(entryId, "entryId");

		DietRow row = getOrCreateRow(userId, date);
		List<DietJsonEntry> medications = new ArrayList<>(dietJsonService.readEntries(row.getCurrentMedications()));
		boolean found = false;
		List<DietJsonEntry> updated = new ArrayList<>(medications.size());
		for (DietJsonEntry entry : medications) {
			if (entry.data() != null && targetId.equals(entry.data().get("entryId"))) {
				Map<String, Object> data = new LinkedHashMap<>(entry.data());
				// 대시보드의 복용 여부 토글은 taken만 전달하므로, null인 편집 필드는 기존 값을 보존한다.
				if (request.dosage() != null) {
					String dosage = trimToNull(request.dosage());
					if (dosage != null) {
						data.put("dosage", dosage);
					} else {
						data.remove("dosage");
					}
				}
				if (request.memo() != null) {
					String memo = trimToNull(request.memo());
					if (memo != null) {
						data.put("memo", memo);
					} else {
						data.remove("memo");
					}
				}
				if (request.taken() != null) {
					data.put("taken", request.taken());
				}
				String time = request.time() != null && !request.time().isBlank()
					? request.time().trim()
					: entry.time();
				updated.add(new DietJsonEntry(time, entry.source(), data));
				found = true;
			} else {
				updated.add(entry);
			}
		}
		if (!found) {
			throw new IllegalArgumentException("medication entry not found.");
		}
		dietDao.updateMedications(row.getId(), dietJsonService.writeEntries(updated));
		return getDiet(userId, date);
	}

	@Transactional
	public DietResponse updateScheduledMedicationStatus(Long userId, UpdateScheduledMedicationStatusRequest request) {
		requireUserId(userId);
		LocalDate date = requireDate(request.date());
		if (request.userMedicationId() == null) {
			throw new IllegalArgumentException("userMedicationId is required.");
		}
		boolean taken = Boolean.TRUE.equals(request.taken());

		// 스케줄 약은 동기화로 'daily' 항목으로 존재하므로, 먼저 동기화해 항목을 보장한다.
		syncUserMedications(userId, date);

		DietRow row = getOrCreateRow(userId, date);
		List<DietJsonEntry> medications = new ArrayList<>(dietJsonService.readEntries(row.getCurrentMedications()));
		String targetKey = "userMedicationId:" + request.userMedicationId();
		boolean found = false;
		List<DietJsonEntry> updated = new ArrayList<>(medications.size());
		for (DietJsonEntry entry : medications) {
			if (isAutoSyncedMedication(entry) && targetKey.equals(medicationKey(entry.data()))) {
				Map<String, Object> data = new LinkedHashMap<>(entry.data());
				data.put("taken", taken);
				updated.add(new DietJsonEntry(entry.time(), entry.source(), data));
				found = true;
			} else {
				updated.add(entry);
			}
		}
		if (!found) {
			throw new IllegalArgumentException("scheduled medication not found for the date.");
		}
		dietDao.updateMedications(row.getId(), dietJsonService.writeEntries(updated));
		return getDiet(userId, date);
	}

	@Transactional
	public DietResponse syncUserFoods(Long userId, LocalDate date) {
		requireUserId(userId);
		LocalDate dietDate = requireDate(date);

		DietRow row = getOrCreateRowForUpdate(userId, dietDate);
		List<DietJsonEntry> foods = new ArrayList<>(dietJsonService.readEntries(row.getConsumedFoods()));
		List<Map<String, Object>> scheduledFoods = dietFoodClient.getScheduledFoodData(userId, dietDate);

		List<DietJsonEntry> synced = new ArrayList<>();
		Set<String> existingKeys = new HashSet<>();
		// 사용자가 그날 삭제한 정기식품 키(userFoodId:끼니). 재동기화 시 다시 만들지 않는다.
		Set<String> suppressedKeys = new HashSet<>();
		for (DietJsonEntry entry : foods) {
			if (isTombstoneFood(entry)) {
				String key = foodKey(entry.data().get("userFoodId"), entry.time());
				if (key != null) {
					suppressedKeys.add(key);
				}
				continue;
			}
			// 자동 항목은 매번 스케줄 기준으로 다시 생성하고, 수동 기록만 보존한다(정기 복용 동기화와 동일).
			if (isLiveAutoFood(entry)) {
				continue;
			}
			synced.add(entry);
		}

		for (Map<String, Object> scheduled : scheduledFoods) {
			if (!(scheduled.get("userFoodId") instanceof Number userFoodIdNumber)) {
				continue;
			}
			long userFoodId = userFoodIdNumber.longValue();
			Double scheduledAmount = scheduled.get("scheduledAmount") instanceof Number value ? value.doubleValue() : null;
			String scheduledUnit = scheduled.get("scheduledAmountUnit") == null
				? null : scheduled.get("scheduledAmountUnit").toString();
			if (scheduledAmount == null || trimToNull(scheduledUnit) == null) {
				scheduledAmount = parseServings(scheduled.get("scheduledQuantity"));
				scheduledUnit = "COUNT";
			}
			FoodAmount foodAmount = requestedFoodAmount(scheduled, scheduledAmount, scheduledUnit, null);
			for (String mealRaw : mealTimesOf(scheduled.get("mealTimes"))) {
				String mealType = normalizeMealType(mealRaw);
				if (mealType == null) {
					continue;
				}
				String key = "userFoodId:" + userFoodId + ":" + mealType;
				if (!existingKeys.add(key)) {
					continue;
				}
				if (suppressedKeys.contains(key)) {
					// 그날 삭제됨 → 다시 만들지 않고 삭제 표식(tombstone)만 유지한다.
					synced.add(tombstoneFood(userFoodId, mealType));
					continue;
				}
				Map<String, Object> data = new LinkedHashMap<>(scheduled);
				data.remove("mealTimes");
				data.remove("scheduledQuantity");
				data.remove("scheduledAmount");
				data.remove("scheduledAmountUnit");
				data.put("auto", true);
				data.put("userFoodId", userFoodId);
				data.put("entryId", UUID.randomUUID().toString());
				putFoodAmount(data, foodAmount);
				synced.add(new DietJsonEntry(mealType, FOOD_SOURCE, data));
			}
		}
		dietDao.updateFoods(row.getId(), dietJsonService.writeEntries(synced));
		return getDiet(userId, dietDate);
	}

	@Transactional
	public DietResponse syncUserMedications(Long userId, LocalDate date) {
		requireUserId(userId);
		LocalDate dietDate = requireDate(date);

		DietRow row = getOrCreateRow(userId, dietDate);
		List<DietJsonEntry> medications = new ArrayList<>(dietJsonService.readEntries(row.getCurrentMedications()));
		List<Map<String, Object>> userMedications = dietMedicationClient.getUserMedicationData(userId);
		Set<String> userMedicationKeys = new HashSet<>();
		for (Map<String, Object> medication : userMedications) {
			String key = medicationKey(medication);
			if (key != null) {
				userMedicationKeys.add(key);
			}
		}

		List<DietJsonEntry> syncedMedications = new ArrayList<>();
		Set<String> existingKeys = new HashSet<>();
		// 재동기화 시 사용자가 기록한 복용여부(taken)가 사라지지 않도록 기존 'daily' 항목의 값을 보존한다.
		Map<String, Object> takenByKey = new HashMap<>();
		for (DietJsonEntry medication : medications) {
			if (isAutoSyncedMedication(medication)) {
				String autoKey = medicationKey(medication.data());
				if (autoKey != null && medication.data().containsKey("taken")) {
					takenByKey.put(autoKey, medication.data().get("taken"));
				}
				continue;
			}

			syncedMedications.add(medication);
			String key = medicationKey(medication.data());
			if (key != null) {
				existingKeys.add(key);
			}
		}

		for (Map<String, Object> medication : userMedications) {
			String key = medicationKey(medication);
			if (key == null || existingKeys.add(key)) {
				Map<String, Object> data = medication;
				if (key != null && takenByKey.containsKey(key)) {
					data = new LinkedHashMap<>(medication);
					data.put("taken", takenByKey.get(key));
				}
				syncedMedications.add(new DietJsonEntry(AUTO_MEDICATION_TIME, MEDICATION_SOURCE, data));
			}
		}
		dietDao.updateMedications(row.getId(), dietJsonService.writeEntries(syncedMedications));
		return getDiet(userId, dietDate);
	}

	@Transactional
	public String buildContext(Long userId, LocalDate date) {
		DietResponse diet = getDiet(userId, date);
		Map<String, Object> userProfile = dietUserClient.getUserProfile(userId);
		List<Map<String, Object>> scheduledMedications = dietMedicationClient.getScheduledMedicationData(userId, date);
		return dietContextBuilder.build(userProfile, diet, scheduledMedications);
	}

	private DietRow getOrCreateRow(Long userId, LocalDate date) {
		requireUserId(userId);
		LocalDate dietDate = requireDate(date);
		dietDao.insertEmpty(userId, dietDate);
		return dietDao.findByUserIdAndDate(userId, dietDate);
	}

	private DietRow getOrCreateRowForUpdate(Long userId, LocalDate date) {
		requireUserId(userId);
		LocalDate dietDate = requireDate(date);
		dietDao.insertEmpty(userId, dietDate);
		return dietDao.findByUserIdAndDateForUpdate(userId, dietDate);
	}

	private DietResponse toResponse(DietRow row) {
		// 삭제 표식(tombstone)은 내부 동기화용이므로 응답·화면·컨텍스트에는 노출하지 않는다.
		List<DietJsonEntry> visibleFoods = new ArrayList<>();
		for (DietJsonEntry entry : dietJsonService.readEntries(row.getConsumedFoods())) {
			if (!isTombstoneFood(entry)) {
				visibleFoods.add(entry);
			}
		}
		return new DietResponse(
			row.getId(),
			row.getUserId(),
			row.getDietDate(),
			visibleFoods,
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

	private boolean isAutoFood(DietJsonEntry entry) {
		return entry != null
			&& FOOD_SOURCE.equals(entry.source())
			&& entry.data() != null
			&& Boolean.TRUE.equals(entry.data().get("auto"))
			&& entry.data().get("userFoodId") != null;
	}

	private boolean isLiveAutoFood(DietJsonEntry entry) {
		return isAutoFood(entry) && !Boolean.TRUE.equals(entry.data().get("removed"));
	}

	private boolean isTombstoneFood(DietJsonEntry entry) {
		return isAutoFood(entry) && Boolean.TRUE.equals(entry.data().get("removed"));
	}

	// 삭제 표식: 영양값·foodId 없이 userFoodId·끼니만 담아 다른 집계에 영향이 없다.
	private DietJsonEntry tombstoneFood(Object userFoodId, String mealType) {
		Map<String, Object> data = new LinkedHashMap<>();
		data.put("auto", true);
		data.put("removed", true);
		data.put("userFoodId", userFoodId);
		data.put("entryId", UUID.randomUUID().toString());
		return new DietJsonEntry(mealType, FOOD_SOURCE, data);
	}

	private String foodKey(Object userFoodId, String mealType) {
		String normalized = normalizeMealType(mealType);
		if (userFoodId == null || normalized == null) {
			return null;
		}
		return "userFoodId:" + userFoodId + ":" + normalized;
	}

	private List<String> mealTimesOf(Object value) {
		List<String> result = new ArrayList<>();
		if (value instanceof List<?> list) {
			for (Object item : list) {
				if (item != null) {
					result.add(item.toString());
				}
			}
		}
		return result;
	}

	private String normalizeMealType(String mealType) {
		if (mealType == null) {
			return null;
		}
		String normalized = mealType.trim().toUpperCase();
		return MEAL_TYPES.contains(normalized) ? normalized : null;
	}

	// 정기 식품 수량("2인분", "0.5" 등)에서 앞쪽 숫자를 인분 수로 파싱한다. 없으면 1인분.
	private double parseServings(Object value) {
		if (value == null) {
			return 1.0;
		}
		Matcher matcher = SERVINGS_PATTERN.matcher(value.toString());
		if (matcher.find()) {
			try {
				double parsed = Double.parseDouble(matcher.group());
				return parsed > 0 ? parsed : 1.0;
			} catch (NumberFormatException e) {
				return 1.0;
			}
		}
		return 1.0;
	}

	private boolean isAutoSyncedMedication(DietJsonEntry entry) {
		return entry != null
			&& AUTO_MEDICATION_TIME.equals(entry.time())
			&& MEDICATION_SOURCE.equals(entry.source())
			&& medicationKey(entry.data()) != null;
	}

	private String medicationKey(Map<String, Object> medication) {
		if (medication == null) {
			return null;
		}

		Object userMedicationId = medication.get("userMedicationId");
		if (userMedicationId != null) {
			return "userMedicationId:" + userMedicationId;
		}
		Object medicationId = medication.get("medicationId");
		if (medicationId != null) {
			return "medicationId:" + medicationId;
		}
		Object itemSeq = medication.get("itemSeq");
		if (itemSeq != null && !itemSeq.toString().isBlank()) {
			return "itemSeq:" + itemSeq;
		}

		return null;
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

	private FoodAmount requestedFoodAmount(Map<String, Object> foodData, Double amount, String amountUnit,
		Double legacyQuantity) {
		String unit = trimToNull(amountUnit);
		if (unit != null) {
			unit = unit.toUpperCase();
		}
		if (amount != null || unit != null) {
			if (amount == null || amount <= 0) {
				throw new IllegalArgumentException("amount must be positive.");
			}
			if (unit == null || !AMOUNT_UNITS.contains(unit)) {
				throw new IllegalArgumentException("amountUnit must be COUNT or GRAM.");
			}
			double grams = "GRAM".equals(unit) ? amount : amount * servingWeight(foodData);
			return new FoodAmount(amount, unit, grams, grams / 100.0);
		}

		double quantity = normalizeQuantity(legacyQuantity);
		double grams = quantity * 100.0;
		return new FoodAmount(grams / servingWeight(foodData), "COUNT", grams, quantity);
	}

	private double servingWeight(Map<String, Object> foodData) {
		return foodData.get("servingWeight") instanceof Number weight && weight.doubleValue() > 0
			? weight.doubleValue() : 100.0;
	}

	private void putFoodAmount(Map<String, Object> foodData, FoodAmount foodAmount) {
		foodData.put("amount", foodAmount.amount());
		foodData.put("amountUnit", foodAmount.unit());
		foodData.put("calculatedGrams", foodAmount.grams());
		foodData.put("quantity", foodAmount.quantity());
	}

	private record FoodAmount(double amount, String unit, double grams, double quantity) {
	}

	private String trimToNull(String value) {
		if (value == null) {
			return null;
		}
		String trimmed = value.trim();
		return trimmed.isEmpty() ? null : trimmed;
	}
}
