package com.medimeal.backend.domain.dashboard.service;

import java.time.LocalDate;
import java.time.Period;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.ToDoubleFunction;

import org.springframework.stereotype.Service;

import com.medimeal.backend.domain.dashboard.dao.DashboardDao;
import com.medimeal.backend.domain.dashboard.dto.DashboardResponse;
import com.medimeal.backend.domain.dashboard.dto.PeerDietRow;
import com.medimeal.backend.domain.dashboard.dto.WeightRecord;
import com.medimeal.backend.domain.diet.dao.DietDao;
import com.medimeal.backend.domain.diet.dto.DietJsonEntry;
import com.medimeal.backend.domain.diet.dto.DietRow;
import com.medimeal.backend.domain.diet.service.DietJsonService;
import com.medimeal.backend.domain.medication.dto.ScheduledMedicationItem;
import com.medimeal.backend.domain.medication.service.MedicationService;
import com.medimeal.backend.domain.user.dto.NutritionGoalResponse;
import com.medimeal.backend.domain.user.dto.UserProfileResponse;
import com.medimeal.backend.domain.user.service.NutritionGoalService;
import com.medimeal.backend.domain.user.service.UserService;

/**
 * 프로필·영양 목표·식단 JSON·복약 일정을 읽어 대시보드 전용 조회 모델로 집계한다.
 * 점수와 조언은 의료 판단이 아니라 기록 습관을 보여 주는 참고 지표다.
 */
@Service
public class DashboardService {
	// 동일 연령대·성별 사용자가 이 수보다 적으면 개인 추론을 막기 위해 비교값을 숨긴다.
	private static final int PEER_PRIVACY_MIN = 5;

	private final UserService userService;
	private final NutritionGoalService nutritionGoalService;
	private final DietDao dietDao;
	private final DietJsonService dietJsonService;
	private final MedicationService medicationService;
	private final DashboardDao dashboardDao;
	private final DashboardAiAdviceService dashboardAiAdviceService;

	public DashboardService(UserService userService, NutritionGoalService nutritionGoalService,
		DietDao dietDao, DietJsonService dietJsonService, MedicationService medicationService,
		DashboardDao dashboardDao, DashboardAiAdviceService dashboardAiAdviceService) {
		this.userService = userService;
		this.nutritionGoalService = nutritionGoalService;
		this.dietDao = dietDao;
		this.dietJsonService = dietJsonService;
		this.medicationService = medicationService;
		this.dashboardDao = dashboardDao;
		this.dashboardAiAdviceService = dashboardAiAdviceService;
	}

	public DashboardResponse getDashboard(Long userId, LocalDate date) {
		if (userId == null || userId <= 0) throw new IllegalArgumentException("userId is required.");
		UserProfileResponse profile = userService.getProfileById(userId);
		if (profile == null) throw new IllegalArgumentException("user not found.");

		NutritionGoalResponse goal = nutritionGoalService.getGoal(userId);
		LocalDate start = date.minusDays(89);
		List<DietRow> rows = dietDao.findByUserIdAndDateRange(userId, start, date);
		Map<LocalDate, DailyMetrics> daily = new LinkedHashMap<>();
		for (DietRow row : rows) daily.put(row.getDietDate(), analyze(row.getConsumedFoods(), row.getCurrentMedications()));

		DailyMetrics today = daily.getOrDefault(date, DailyMetrics.empty());
		Set<LocalDate> recordedDates = new LinkedHashSet<>();
		daily.forEach((day, metrics) -> { if (metrics.foodRecorded()) recordedDates.add(day); });
		DashboardResponse.Medication medication = buildMedication(userId, date, today.medications());
		int streak = streakAt(recordedDates, date);

		DashboardResponse.Summary summary = new DashboardResponse.Summary(
			today.mainMealCount(), 3, round1(today.calories()), safe(goal.calories(), 2000),
			medication.completed(), medication.total(), streak
		);

		return new DashboardResponse(
			date,
			profile.getNickname() == null || profile.getNickname().isBlank() ? profile.getName() : profile.getNickname(),
			summary,
			buildWeight(userId, profile, date),
			buildRoutine(daily, recordedDates, date, goal),
			buildPeerComparison(userId, profile, date, daily, goal),
			buildYesterday(daily.get(date.minusDays(1)), date.minusDays(1), goal),
			medication,
			dashboardAiAdviceService.getStoredAdvice(userId, date),
			new DashboardResponse.Goals(safe(goal.calories(), 2000), safe(goal.protein(), 60), safe(goal.sodium(), 2000))
		);
	}

	public DashboardResponse.Advice generateAiAdvice(Long userId, LocalDate date) {
		return dashboardAiAdviceService.generateAdvice(userId, date);
	}

	private DashboardResponse.Weight buildWeight(Long userId, UserProfileResponse profile, LocalDate date) {
		List<WeightRecord> records = dashboardDao.findWeightRecords(userId, date.minusDays(89), date);
		List<DashboardResponse.WeightPoint> points = records.stream()
			.filter(item -> item.weight() != null)
			.map(item -> new DashboardResponse.WeightPoint(item.recordDate(), round1(item.weight())))
			.toList();
		Double current = profile.getWeight();
		if (current == null && !points.isEmpty()) current = points.get(points.size() - 1).weight();
		Double comparison = records.stream()
			.filter(item -> !item.recordDate().isAfter(date.minusDays(7)))
			.max(Comparator.comparing(WeightRecord::recordDate))
			.map(WeightRecord::weight)
			.orElse(records.isEmpty() ? null : records.get(0).weight());
		Double change = current == null || comparison == null ? null : round1(current - comparison);
		return new DashboardResponse.Weight(
			current == null ? null : round1(current),
			profile.getTargetWeight() == null ? null : round1(profile.getTargetWeight()),
			change,
			points
		);
	}

	private List<DashboardResponse.RoutinePoint> buildRoutine(Map<LocalDate, DailyMetrics> daily,
		Set<LocalDate> recordedDates, LocalDate date, NutritionGoalResponse goal) {
		List<DashboardResponse.RoutinePoint> result = new ArrayList<>();
		for (LocalDate day = date.minusDays(6); !day.isAfter(date); day = day.plusDays(1)) {
			DailyMetrics metrics = daily.get(day);
			result.add(new DashboardResponse.RoutinePoint(
				day,
				metrics == null || !metrics.foodRecorded() ? null : nutritionScore(metrics, goal),
				metrics == null || !metrics.foodRecorded() ? null : round1(metrics.calories()),
				metrics == null || !metrics.foodRecorded() ? null : round1(metrics.protein()),
				metrics == null || !metrics.foodRecorded() ? null : round1(metrics.sodium()),
				metrics == null || metrics.medications().isEmpty() ? null : medicationRate(metrics.medications()),
				streakAt(recordedDates, day)
			));
		}
		return result;
	}

	private DashboardResponse.PeerComparison buildPeerComparison(Long userId, UserProfileResponse profile,
		LocalDate date, Map<LocalDate, DailyMetrics> daily, NutritionGoalResponse goal) {
		if (profile.getBirthDate() == null || profile.getGender() == null) {
			return new DashboardResponse.PeerComparison(false, "프로필 정보 필요", 0, List.of());
		}
		LocalDate birthDate;
		try {
			birthDate = LocalDate.parse(profile.getBirthDate());
		} catch (RuntimeException exception) {
			return new DashboardResponse.PeerComparison(false, "프로필 정보 필요", 0, List.of());
		}
		int age = Math.max(0, Period.between(birthDate, date).getYears());
		int ageBand = age / 10;
		String genderLabel = switch (profile.getGender()) {
			case "MALE" -> "남성";
			case "FEMALE" -> "여성";
			default -> "기타";
		};
		String groupLabel = (ageBand * 10) + "대 " + genderLabel;
		int sampleSize = dashboardDao.countPeers(userId, profile.getGender(), ageBand, date);
		if (sampleSize < PEER_PRIVACY_MIN) {
			return new DashboardResponse.PeerComparison(false, groupLabel, sampleSize, List.of());
		}

		List<PeerDietRow> peerRows = dashboardDao.findPeerDietRows(userId, profile.getGender(), ageBand,
			date, date.minusDays(6), date);
		Map<Long, List<PeerDay>> peerDays = new LinkedHashMap<>();
		for (PeerDietRow row : peerRows) {
			DailyMetrics metrics = analyze(row.getConsumedFoods(), row.getCurrentMedications());
			peerDays.computeIfAbsent(row.getUserId(), ignored -> new ArrayList<>())
				.add(new PeerDay(metrics, safe(row.getTargetCalories(), 2000),
					safe(row.getTargetProtein(), 60), safe(row.getTargetSodium(), 2000)));
		}

		List<DailyMetrics> mineDays = lastRecordedDays(daily, date, 7);
		double mineNutrition = average(mineDays, item -> nutritionScore(item, goal));
		double mineProtein = ratio(average(mineDays, DailyMetrics::protein), safe(goal.protein(), 60));
		double mineSodium = ratio(average(mineDays, DailyMetrics::sodium), safe(goal.sodium(), 2000));
		double mineMedication = averageMedication(mineDays);

		List<PeerAggregate> peers = peerDays.values().stream().map(this::aggregatePeer).toList();
		return new DashboardResponse.PeerComparison(true, groupLabel, sampleSize, List.of(
			new DashboardResponse.ComparisonMetric("nutrition", "영양 목표 달성률", round1(mineNutrition), round1(averagePeer(peers, PeerAggregate::nutrition)), "%", false),
			new DashboardResponse.ComparisonMetric("protein", "단백질 섭취", round1(mineProtein), round1(averagePeer(peers, PeerAggregate::protein)), "% (목표 대비)", false),
			new DashboardResponse.ComparisonMetric("sodium", "나트륨 섭취", round1(mineSodium), round1(averagePeer(peers, PeerAggregate::sodium)), "% (목표 대비)", true),
			new DashboardResponse.ComparisonMetric("medication", "복약 완료율", round1(mineMedication), round1(averagePeer(peers, PeerAggregate::medication)), "%", false)
		));
	}

	private DashboardResponse.YesterdayMeals buildYesterday(DailyMetrics metrics, LocalDate date,
		NutritionGoalResponse goal) {
		DailyMetrics value = metrics == null ? DailyMetrics.empty() : metrics;
		Map<String, List<DashboardResponse.FoodItem>> byMeal = new LinkedHashMap<>();
		for (String key : List.of("BREAKFAST", "LUNCH", "DINNER", "SNACK")) byMeal.put(key, new ArrayList<>());
		for (DietJsonEntry entry : value.foods()) {
			Map<String, Object> data = entry.data() == null ? Map.of() : entry.data();
			Map<String, Object> nutrients = objectMap(data.get("nutrients"));
			double quantity = number(data.get("quantity"), 1);
			double calories = number(nutrients.get("calories"), 0) * quantity;
			String name = text(data.get("name"), "이름 없는 음식");
			String amount = foodAmountLabel(data, quantity);
			byMeal.computeIfAbsent(entry.time(), ignored -> new ArrayList<>())
				.add(new DashboardResponse.FoodItem(name, amount, round1(calories)));
		}
		Map<String, String> labels = Map.of("BREAKFAST", "아침", "LUNCH", "점심", "DINNER", "저녁", "SNACK", "간식");
		List<DashboardResponse.MealGroup> groups = byMeal.entrySet().stream().map(item ->
			new DashboardResponse.MealGroup(item.getKey(), labels.getOrDefault(item.getKey(), item.getKey()),
				round1(item.getValue().stream().mapToDouble(DashboardResponse.FoodItem::calories).sum()), item.getValue())
		).toList();
		return new DashboardResponse.YesterdayMeals(date, round1(value.calories()), safe(goal.calories(), 2000),
			round1(value.protein()), safe(goal.protein(), 60), round1(value.sodium()), safe(goal.sodium(), 2000), groups);
	}

	private DashboardResponse.Medication buildMedication(Long userId, LocalDate date,
		List<DietJsonEntry> entries) {
		Map<Long, Boolean> scheduledTaken = new LinkedHashMap<>();
		List<DashboardResponse.MedicationItem> items = new ArrayList<>();
		for (DietJsonEntry entry : entries) {
			Map<String, Object> data = entry.data() == null ? Map.of() : entry.data();
			if ("daily".equals(entry.time())) {
				Long id = longNumber(data.get("userMedicationId"));
				if (id != null) scheduledTaken.put(id, Boolean.TRUE.equals(data.get("taken")));
				continue;
			}
			String id = text(data.get("entryId"), entry.time() + "-direct");
			items.add(new DashboardResponse.MedicationItem("direct-" + id, medicationName(data),
				text(data.get("dosage"), "복용량 미지정"), directTimeLabel(entry.time()),
				!Boolean.FALSE.equals(data.get("taken")), false));
		}
		for (ScheduledMedicationItem item : medicationService.getScheduledMedications(userId, date)) {
			items.add(new DashboardResponse.MedicationItem("scheduled-" + item.userMedicationId(), item.itemName(),
				item.dosage() == null || item.dosage().isBlank() ? "복용량 미지정" : item.dosage(),
				item.doseTimes().isEmpty() ? "시간 미지정" : item.doseTimes().stream().map(this::doseTimeLabel).reduce((a, b) -> a + ", " + b).orElse("시간 미지정"),
				Boolean.TRUE.equals(scheduledTaken.get(item.userMedicationId())), true));
		}
		items.sort(Comparator.comparing(DashboardResponse.MedicationItem::taken).thenComparing(DashboardResponse.MedicationItem::time));
		int completed = (int)items.stream().filter(DashboardResponse.MedicationItem::taken).count();
		return new DashboardResponse.Medication(completed, items.size(), items);
	}

	private DailyMetrics analyze(String foodsJson, String medicationsJson) {
		List<DietJsonEntry> foods = dietJsonService.readEntries(foodsJson);
		List<DietJsonEntry> medications = dietJsonService.readEntries(medicationsJson);
		double calories = 0;
		double protein = 0;
		double sodium = 0;
		Set<String> meals = new LinkedHashSet<>();
		for (DietJsonEntry entry : foods) {
			Map<String, Object> data = entry.data() == null ? Map.of() : entry.data();
			Map<String, Object> nutrients = objectMap(data.get("nutrients"));
			double quantity = number(data.get("quantity"), 1);
			calories += number(nutrients.get("calories"), 0) * quantity;
			protein += number(nutrients.get("protein"), 0) * quantity;
			sodium += number(nutrients.get("sodium"), 0) * quantity;
			if (List.of("BREAKFAST", "LUNCH", "DINNER").contains(entry.time())) meals.add(entry.time());
		}
		return new DailyMetrics(!foods.isEmpty(), calories, protein, sodium, meals.size(), foods, medications);
	}

	private double nutritionScore(DailyMetrics metrics, NutritionGoalResponse goal) {
		// 열량·단백질·나트륨의 목표 대비 점수를 같은 비중으로 평균한다.
		double calorieGoal = safe(goal.calories(), 2000);
		double proteinGoal = safe(goal.protein(), 60);
		double sodiumGoal = safe(goal.sodium(), 2000);
		double calorieScore = Math.max(0, 100 - Math.abs(metrics.calories() - calorieGoal) / calorieGoal * 100);
		double proteinScore = Math.min(100, ratio(metrics.protein(), proteinGoal));
		double sodiumScore = metrics.sodium() <= sodiumGoal ? 100 : Math.min(100, ratio(sodiumGoal, metrics.sodium()));
		return round1((calorieScore + proteinScore + sodiumScore) / 3);
	}

	private double medicationRate(List<DietJsonEntry> entries) {
		if (entries.isEmpty()) return 0;
		long completed = entries.stream().filter(entry -> entry.data() == null || !Boolean.FALSE.equals(entry.data().get("taken"))).count();
		return round1(completed * 100.0 / entries.size());
	}

	private int streakAt(Set<LocalDate> dates, LocalDate date) {
		int streak = 0;
		for (LocalDate day = date; dates.contains(day); day = day.minusDays(1)) streak++;
		return streak;
	}

	private List<DailyMetrics> lastRecordedDays(Map<LocalDate, DailyMetrics> daily, LocalDate date, int days) {
		return daily.entrySet().stream()
			.filter(item -> !item.getKey().isBefore(date.minusDays(days - 1)) && !item.getKey().isAfter(date))
			.map(Map.Entry::getValue)
			.filter(DailyMetrics::foodRecorded)
			.toList();
	}

	private PeerAggregate aggregatePeer(List<PeerDay> days) {
		List<PeerDay> foodDays = days.stream().filter(item -> item.metrics().foodRecorded()).toList();
		double nutrition = foodDays.stream().mapToDouble(item -> peerNutritionScore(item.metrics(), item)).average().orElse(0);
		double protein = foodDays.stream().mapToDouble(item -> ratio(item.metrics().protein(), item.proteinGoal())).average().orElse(0);
		double sodium = foodDays.stream().mapToDouble(item -> ratio(item.metrics().sodium(), item.sodiumGoal())).average().orElse(0);
		double medication = days.stream().filter(item -> !item.metrics().medications().isEmpty())
			.mapToDouble(item -> medicationRate(item.metrics().medications())).average().orElse(0);
		return new PeerAggregate(nutrition, protein, sodium, medication);
	}

	private double peerNutritionScore(DailyMetrics metrics, PeerDay goal) {
		double calorieScore = Math.max(0, 100 - Math.abs(metrics.calories() - goal.calorieGoal()) / goal.calorieGoal() * 100);
		double proteinScore = Math.min(100, ratio(metrics.protein(), goal.proteinGoal()));
		double sodiumScore = metrics.sodium() <= goal.sodiumGoal() ? 100 : Math.min(100, ratio(goal.sodiumGoal(), metrics.sodium()));
		return (calorieScore + proteinScore + sodiumScore) / 3;
	}

	private double average(List<DailyMetrics> values, ToDoubleFunction<DailyMetrics> mapper) {
		return values.stream().mapToDouble(mapper).average().orElse(0);
	}

	private double averageMedication(List<DailyMetrics> values) {
		return values.stream().filter(item -> !item.medications().isEmpty())
			.mapToDouble(item -> medicationRate(item.medications())).average().orElse(0);
	}

	private double averagePeer(List<PeerAggregate> values, ToDoubleFunction<PeerAggregate> mapper) {
		return values.stream().mapToDouble(mapper).average().orElse(0);
	}

	private double safe(Double value, double fallback) { return value == null || value <= 0 ? fallback : value; }
	private double ratio(double value, double goal) { return goal <= 0 ? 0 : value / goal * 100; }
	private double round1(double value) { return Math.round(value * 10.0) / 10.0; }
	private String formatAmount(double grams) { return Math.round(grams) + "g"; }
	private String foodAmountLabel(Map<String, Object> data, double quantity) {
		double amount = number(data.get("amount"), 0);
		String unit = text(data.get("amountUnit"), "");
		if (amount > 0 && ("COUNT".equals(unit) || "GRAM".equals(unit))) {
			return formatNumber(amount) + ("GRAM".equals(unit) ? "g" : "개");
		}
		return formatAmount(quantity * 100);
	}
	private String formatNumber(double value) {
		double rounded = round1(value);
		return rounded == Math.rint(rounded) ? Long.toString(Math.round(rounded)) : Double.toString(rounded);
	}

	@SuppressWarnings("unchecked")
	private Map<String, Object> objectMap(Object value) {
		return value instanceof Map<?, ?> map ? (Map<String, Object>)map : Map.of();
	}

	private double number(Object value, double fallback) {
		if (value instanceof Number number) return number.doubleValue();
		try { return value == null ? fallback : Double.parseDouble(String.valueOf(value)); }
		catch (NumberFormatException exception) { return fallback; }
	}

	private Long longNumber(Object value) {
		if (value instanceof Number number) return number.longValue();
		try { return value == null ? null : Long.valueOf(String.valueOf(value)); }
		catch (NumberFormatException exception) { return null; }
	}

	private String text(Object value, String fallback) {
		return value == null || String.valueOf(value).isBlank() ? fallback : String.valueOf(value);
	}

	private String medicationName(Map<String, Object> data) {
		if (data.get("itemName") != null) return String.valueOf(data.get("itemName"));
		Map<String, Object> medication = objectMap(data.get("medication"));
		return text(medication.get("itemName"), "이름 없는 약물");
	}

	private String directTimeLabel(String value) {
		return switch (value == null ? "" : value) {
			case "morning" -> "아침";
			case "lunch" -> "점심";
			case "evening" -> "저녁";
			case "bedtime" -> "취침 전";
			case "as_needed" -> "필요 시";
			default -> "시간 미지정";
		};
	}

	private String doseTimeLabel(String value) {
		return switch (value == null ? "" : value) {
			case "MORNING" -> "아침";
			case "LUNCH" -> "점심";
			case "DINNER" -> "저녁";
			case "BEDTIME" -> "취침 전";
			default -> value;
		};
	}

	private record DailyMetrics(boolean foodRecorded, double calories, double protein, double sodium,
		int mainMealCount, List<DietJsonEntry> foods, List<DietJsonEntry> medications) {
		private static DailyMetrics empty() { return new DailyMetrics(false, 0, 0, 0, 0, List.of(), List.of()); }
	}

	private record PeerDay(DailyMetrics metrics, double calorieGoal, double proteinGoal, double sodiumGoal) { }
	private record PeerAggregate(double nutrition, double protein, double sodium, double medication) { }
}
