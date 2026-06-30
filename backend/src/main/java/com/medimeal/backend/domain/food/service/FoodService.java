package com.medimeal.backend.domain.food.service;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.medimeal.backend.domain.food.dao.FoodDao;
import com.medimeal.backend.domain.food.dto.FoodCalendarDay;
import com.medimeal.backend.domain.food.dto.FoodCalendarResponse;
import com.medimeal.backend.domain.food.dto.FoodDetailData;
import com.medimeal.backend.domain.food.dto.FoodDetailResponse;
import com.medimeal.backend.domain.food.dto.FoodSearchResponse;
import com.medimeal.backend.domain.food.dto.RegisterUserFoodRequest;
import com.medimeal.backend.domain.food.dto.ScheduledFoodItem;
import com.medimeal.backend.domain.food.dto.UpdateFoodScheduleRequest;
import com.medimeal.backend.domain.food.dto.UserFoodItem;
import com.medimeal.backend.domain.food.dto.UserFoodResponse;
import com.medimeal.backend.domain.food.dto.UserFoodRow;

@Service
public class FoodService {

	private static final int DEFAULT_PAGE = 1;
	private static final int DEFAULT_SIZE = 20;
	private static final int MAX_SIZE = 100;
	private static final Set<String> MEAL_TIMES = Set.of("BREAKFAST", "LUNCH", "DINNER", "SNACK");
	private static final Set<String> AMOUNT_UNITS = Set.of("COUNT", "GRAM");
	private static final Pattern AMOUNT_PATTERN = Pattern.compile("[0-9]+(\\.[0-9]+)?");

	private final DatabaseFoodDataProvider databaseFoodDataProvider;
	private final FoodApiDataProvider foodApiDataProvider;
	private final FoodDao foodDao;
	private final ObjectMapper objectMapper;

	public FoodService(DatabaseFoodDataProvider databaseFoodDataProvider, FoodApiDataProvider foodApiDataProvider,
			FoodDao foodDao, ObjectMapper objectMapper) {
		this.databaseFoodDataProvider = databaseFoodDataProvider;
		this.foodApiDataProvider = foodApiDataProvider;
		this.foodDao = foodDao;
		this.objectMapper = objectMapper;
	}

	public FoodSearchResponse search(String keyword, int page, int size) {
		String normalizedKeyword = normalizeKeyword(keyword);
		int normalizedPage = normalizePage(page);
		int normalizedSize = normalizeSize(size);
		int offset = (normalizedPage - 1) * normalizedSize;
		return new FoodSearchResponse(databaseFoodDataProvider.search(normalizedKeyword, offset, normalizedSize),
				normalizedPage, normalizedSize, databaseFoodDataProvider.count(normalizedKeyword));
	}

	public UserFoodResponse getUserFoods(Long userId) {
		requireUserId(userId);
		return new UserFoodResponse(userId, foodDao.findUserFoods(userId).stream().map(this::toUserFoodItem).toList());
	}

	// 정기 식품 일정을 월 단위 캘린더로 (약물 정기 복용 캘린더와 동일 형태)
	public FoodCalendarResponse getFoodCalendar(Long userId, int year, int month) {
		requireUserId(userId);
		YearMonth yearMonth = requireYearMonth(year, month);
		LocalDate monthStart = yearMonth.atDay(1);
		LocalDate monthEnd = yearMonth.atEndOfMonth();
		List<UserFoodRow> candidates = foodDao.findScheduleCandidates(userId, monthStart, monthEnd);
		List<FoodCalendarDay> days = new ArrayList<>();

		for (LocalDate date = monthStart; !date.isAfter(monthEnd); date = date.plusDays(1)) {
			LocalDate target = date;
			List<ScheduledFoodItem> foods = candidates.stream().filter(row -> isScheduledOn(row, target))
					.map(this::toScheduledFoodItem).toList();
			days.add(new FoodCalendarDay(target, foods));
		}

		return new FoodCalendarResponse(yearMonth.getYear(), yearMonth.getMonthValue(), days);
	}

	public List<ScheduledFoodItem> getScheduledFoods(Long userId, LocalDate date) {
		requireUserId(userId);
		if (date == null) {
			throw new IllegalArgumentException("date is required.");
		}
		return foodDao.findScheduleCandidates(userId, date, date).stream().filter(row -> isScheduledOn(row, date))
				.map(this::toScheduledFoodItem).toList();
	}

	private boolean isScheduledOn(UserFoodRow row, LocalDate date) {
		if (row.startDate() == null || row.intervalDays() == null || row.intervalDays() <= 0) {
			return false;
		}
		if (date.isBefore(row.startDate()) || (row.endDate() != null && date.isAfter(row.endDate()))) {
			return false;
		}

		long days = ChronoUnit.DAYS.between(row.startDate(), date);
		return days >= 0 && days % row.intervalDays() == 0;
	}

	private ScheduledFoodItem toScheduledFoodItem(UserFoodRow row) {
		return new ScheduledFoodItem(row.userFoodId(), row.foodId(), row.name(), row.category(), row.servingWeight(),
				row.calories(), row.carbohydrate(), row.protein(), row.fat(), row.sodium(), row.quantity(),
				row.amount(), row.amountUnit(), readMealTimes(row.mealTimesJson()));
	}

	private YearMonth requireYearMonth(int year, int month) {
		if (year < 2000 || year > 2100) {
			throw new IllegalArgumentException("year is out of range.");
		}
		if (month < 1 || month > 12) {
			throw new IllegalArgumentException("month is out of range.");
		}

		return YearMonth.of(year, month);
	}

	@Transactional
	public void registerUserFood(Long userId, RegisterUserFoodRequest request) {
		requireUserId(userId);
		if (request == null || request.foodId() == null || request.foodId() <= 0) {
			throw new IllegalArgumentException("foodId is required.");
		}

		FoodDetailData food = foodDao.findFoodById(request.foodId());
		if (food == null) {
			throw new IllegalArgumentException("food not found.");
		}

		validateSchedule(request.startDate(), request.endDate(), request.intervalDays(), request.mealTimes(), true);
		boolean scheduled = request.startDate() != null || request.intervalDays() != null
				|| (request.mealTimes() != null && !request.mealTimes().isEmpty());
		AmountSelection selection = amountSelection(request.amount(), request.amountUnit(), request.quantity(),
				scheduled);
		foodDao.insertUserFood(userId, request.foodId(), trimToNull(request.memo()), selection.legacyQuantity(),
				selection.amount(), selection.unit(), request.favorite(), request.startDate(), request.endDate(),
				request.intervalDays(), writeMealTimes(request.mealTimes()));
	}

	@Transactional
	public void updateFoodSchedule(Long userId, Long userFoodId, UpdateFoodScheduleRequest request) {
		requireUserId(userId);
		requireUserFoodId(userFoodId);
		if (request == null) {
			throw new IllegalArgumentException("schedule request is required.");
		}

		validateSchedule(request.startDate(), request.endDate(), request.intervalDays(), request.mealTimes(), false);
		AmountSelection selection = amountSelection(request.amount(), request.amountUnit(), request.quantity(), true);
		foodDao.updateFoodSchedule(userId, userFoodId, request.startDate(), request.endDate(), request.intervalDays(),
				writeMealTimes(request.mealTimes()), selection.legacyQuantity(), selection.amount(), selection.unit(),
				trimToNull(request.memo()));
	}

	@Transactional
	public void clearFoodSchedule(Long userId, Long userFoodId) {
		requireUserId(userId);
		requireUserFoodId(userFoodId);
		foodDao.clearFoodSchedule(userId, userFoodId);
		// 스케줄 해제 후 즐겨찾기로도 쓰이지 않으면 행을 완전히 삭제(해제 후 부활 방지).
		foodDao.deleteUserFoodIfUnused(userId, userFoodId);
	}

	@Transactional
	public void deleteUserFood(Long userId, Long userFoodId) {
		requireUserId(userId);
		if (userFoodId == null || userFoodId <= 0) {
			throw new IllegalArgumentException("userFoodId is required.");
		}

		foodDao.clearUserFoodFavorite(userId, userFoodId);
		foodDao.deleteUserFoodIfUnused(userId, userFoodId);
	}

	private UserFoodItem toUserFoodItem(UserFoodRow row) {
		return new UserFoodItem(row.userFoodId(), row.foodId(), row.externalId(), row.name(), row.category(),
				row.servingUnit(), row.servingWeight(), row.calories(), row.carbohydrate(), row.protein(), row.fat(),
				row.sodium(), row.sugars(), row.source(), row.memo(), row.quantity(), row.amount(), row.amountUnit(),
				row.startDate(), row.endDate(), row.intervalDays(), readMealTimes(row.mealTimesJson()), row.favorite());
	}

	private void validateSchedule(LocalDate startDate, LocalDate endDate, Integer intervalDays, List<String> mealTimes,
			boolean optional) {
		boolean empty = startDate == null && endDate == null && intervalDays == null
				&& (mealTimes == null || mealTimes.isEmpty());
		if (optional && empty) {
			return;
		}

		if (startDate == null) {
			throw new IllegalArgumentException("startDate is required.");
		}
		if (intervalDays == null || intervalDays <= 0) {
			throw new IllegalArgumentException("intervalDays must be positive.");
		}
		if (endDate != null && endDate.isBefore(startDate)) {
			throw new IllegalArgumentException("endDate must not be before startDate.");
		}
		if (mealTimes == null || mealTimes.isEmpty()) {
			throw new IllegalArgumentException("mealTimes is required.");
		}
		for (String mealTime : mealTimes) {
			if (mealTime == null || !MEAL_TIMES.contains(mealTime)) {
				throw new IllegalArgumentException("mealTimes must contain only " + MEAL_TIMES + ".");
			}
		}
	}

	private List<String> readMealTimes(String json) {
		if (json == null || json.isBlank()) {
			return List.of();
		}
		try {
			return objectMapper.readValue(json, new TypeReference<List<String>>() {
			});
		} catch (JsonProcessingException exception) {
			throw new IllegalStateException("mealTimes json parse failed.", exception);
		}
	}

	private String writeMealTimes(List<String> mealTimes) {
		if (mealTimes == null || mealTimes.isEmpty()) {
			return null;
		}
		try {
			return objectMapper.writeValueAsString(mealTimes);
		} catch (JsonProcessingException exception) {
			throw new IllegalStateException("mealTimes json write failed.", exception);
		}
	}

	private void requireUserFoodId(Long userFoodId) {
		if (userFoodId == null || userFoodId <= 0) {
			throw new IllegalArgumentException("userFoodId is required.");
		}
	}

	private void requireUserId(Long userId) {
		if (userId == null || userId <= 0) {
			throw new IllegalArgumentException("userId is required.");
		}
	}

	private String trimToNull(String value) {
		if (value == null) {
			return null;
		}
		String trimmed = value.trim();
		return trimmed.isEmpty() ? null : trimmed;
	}

	private AmountSelection amountSelection(Double amount, String amountUnit, String legacyQuantity, boolean required) {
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
			return new AmountSelection(amount, unit, amount + ("GRAM".equals(unit) ? "g" : "개"));
		}

		String legacy = trimToNull(legacyQuantity);
		if (legacy != null) {
			Matcher matcher = AMOUNT_PATTERN.matcher(legacy);
			if (matcher.find()) {
				double parsed = Double.parseDouble(matcher.group());
				if (parsed > 0) {
					String legacyUnit = legacy.toLowerCase().contains("g") ? "GRAM" : "COUNT";
					return new AmountSelection(parsed, legacyUnit, legacy);
				}
			}
		}

		return required ? new AmountSelection(1.0, "COUNT", "1개") : new AmountSelection(null, null, null);
	}

	private record AmountSelection(Double amount, String unit, String legacyQuantity) {
	}

	public FoodDetailResponse getDetail(Long foodId) {
		if (foodId == null || foodId <= 0) {
			throw new IllegalArgumentException("foodId must be positive.");
		}

		FoodDetailResponse detail = databaseFoodDataProvider.getDetail(foodId);
		if (detail == null) {
			throw new IllegalArgumentException("food not found.");
		}

		return detail;
	}

	public FoodDetailResponse getDetailByFoodCode(String foodCd) {
		String normalizedFoodCd = normalizeKeyword(foodCd);
		FoodDetailResponse detail = databaseFoodDataProvider.getDetailByFoodCode(normalizedFoodCd);
		if (detail == null) {
			detail = foodApiDataProvider.getDetailByFoodCode(normalizedFoodCd);
		}
		if (detail == null) {
			throw new IllegalArgumentException("food not found.");
		}

		return detail;
	}

	private String normalizeKeyword(String keyword) {
		if (keyword == null || keyword.isBlank()) {
			throw new IllegalArgumentException("keyword is required.");
		}

		return keyword.trim();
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
