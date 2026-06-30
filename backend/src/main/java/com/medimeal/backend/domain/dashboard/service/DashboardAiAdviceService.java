package com.medimeal.backend.domain.dashboard.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.time.Period;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.medimeal.backend.domain.dashboard.dao.DashboardDao;
import com.medimeal.backend.domain.dashboard.dto.DashboardAiAdviceRow;
import com.medimeal.backend.domain.dashboard.dto.DashboardResponse;
import com.medimeal.backend.domain.diet.dao.DietDao;
import com.medimeal.backend.domain.diet.dto.DietJsonEntry;
import com.medimeal.backend.domain.diet.dto.DietRow;
import com.medimeal.backend.domain.diet.service.DietJsonService;
import com.medimeal.backend.domain.user.dto.NutritionGoalResponse;
import com.medimeal.backend.domain.user.dto.UserProfileResponse;
import com.medimeal.backend.domain.user.service.NutritionGoalService;
import com.medimeal.backend.domain.user.service.UserService;

/**
 * 사용자가 요청했을 때만 최근 식단을 AI로 분석하고, 입력 해시와 결과를 DB에 저장한다.
 * 같은 입력·프롬프트 버전의 결과가 있으면 모델을 다시 호출하지 않는다.
 */
@Service
public class DashboardAiAdviceService {

	private static final int CONTEXT_DAYS = 7;
	private static final int MAX_FOOD_NAMES_PER_DAY = 12;
	private static final String PROMPT_VERSION = "dashboard-advice-v2";
	private static final String DISCLAIMER = "AI 조언은 의료 진단을 대체하지 않습니다. 건강에 이상이 느껴지면 전문 의료인과 상담하세요.";
	private static final String SYSTEM_PROMPT = """
		너는 임상영양 지식을 갖춘 MediMeal의 전문 식단 코치다.
		제공된 프로필·영양 목표·최근 7일 식단 집계(JSON)만 근거로 한국어 분석을 작성한다.
		사용자를 존중하는 정중한 존댓말('~요' 또는 '~습니다' 말투)을 처음부터 끝까지 유지한다.

		[분석 원칙]
		- 최근 평균 섭취량을 영양 목표와 비교해 가장 큰 차이부터 짚는다.
		- 모든 평가는 제공된 수치에 근거하고, 수치는 단위(kcal·g·mg)와 함께 제시한다.
		- 기록이 부족하면 부족하다고 분명히 밝히고, 제공되지 않은 사실은 추측하지 않는다.
		- 질병을 진단하거나 약의 시작·중단·변경을 지시하지 않는다.

		[작성 형식]
		- headline: 핵심 결론 한 문장(45자 이내). 감탄사·과장 없이 차분한 존댓말로 끝맺는다(예: "~이 부족해 보여요").
		- evidence: 근거 2~3개. 각 항목은 한 줄로, "지표 — 현재값 vs 목표값(차이)"처럼 수치를 포함한다. 중요한 것부터 적는다.
		- actions: 실천 방법 3개. 각 항목은 한 줄의 정중한 권유형 존댓말로 쓰고(예: "~해 보세요"), 구체적인 음식·분량 예시를 담아 바로 실행 가능하게 한다.
		- 모든 문장은 간결하면서도 정중하게, 불필요한 수식어와 항목 간 중복을 피한다. 전문 용어는 쉬운 말로 풀어 쓴다.

		반드시 아래 JSON 하나만 출력하고 코드 블록이나 설명을 덧붙이지 않는다.
		{"headline":"...","evidence":["..."],"actions":["..."]}
		""";

	private final ObjectProvider<ChatClient.Builder> chatClientBuilderProvider;
	private final UserService userService;
	private final NutritionGoalService nutritionGoalService;
	private final DietDao dietDao;
	private final DietJsonService dietJsonService;
	private final DashboardDao dashboardDao;
	private final ObjectMapper objectMapper;
	private final String apiKey;
	private final String modelName;
	// 한 서버에서 같은 사용자의 동시 클릭이 중복 모델 호출로 이어지지 않게 직렬화한다.
	private final Map<Long, Object> generationLocks = new ConcurrentHashMap<>();

	public DashboardAiAdviceService(
		ObjectProvider<ChatClient.Builder> chatClientBuilderProvider,
		UserService userService,
		NutritionGoalService nutritionGoalService,
		DietDao dietDao,
		DietJsonService dietJsonService,
		DashboardDao dashboardDao,
		ObjectMapper objectMapper,
		@Value("${medimeal.chat.api-key:}") String apiKey,
		@Value("${spring.ai.openai.chat.options.model:}") String modelName
	) {
		this.chatClientBuilderProvider = chatClientBuilderProvider;
		this.userService = userService;
		this.nutritionGoalService = nutritionGoalService;
		this.dietDao = dietDao;
		this.dietJsonService = dietJsonService;
		this.dashboardDao = dashboardDao;
		this.objectMapper = objectMapper;
		this.apiKey = apiKey;
		this.modelName = modelName;
	}

	public DashboardResponse.Advice getStoredAdvice(Long userId, LocalDate date) {
		AdviceInput input = buildInput(userId, date);
		DashboardAiAdviceRow row = dashboardDao.findAiAdvice(userId, date);
		if (row == null) {
			return emptyAdvice(input.recordedDays() > 0);
		}

		boolean stale = !cacheMatches(row, input);
		return toResponse(row, stale, input.recordedDays() > 0);
	}

	public DashboardResponse.Advice generateAdvice(Long userId, LocalDate date) {
		Object lock = generationLocks.computeIfAbsent(userId, ignored -> new Object());
		synchronized (lock) {
			AdviceInput input = buildInput(userId, date);
			if (input.recordedDays() == 0) {
				throw new IllegalArgumentException("최근 7일 식단 기록이 없어 AI 분석을 만들 수 없습니다.");
			}

			DashboardAiAdviceRow cached = dashboardDao.findAiAdvice(userId, date);
			if (cached != null && cacheMatches(cached, input)) {
				return toResponse(cached, false, true);
			}

			requireApiKey();
			String raw = requireChatClient().build()
				.prompt()
				.system(SYSTEM_PROMPT)
				.user("분석 기준 데이터(JSON):\n" + input.contextJson())
				.call()
				.content();
			StoredAdvice generated = parseModelResponse(raw);
			dashboardDao.upsertAiAdvice(userId, date, input.hash(), PROMPT_VERSION,
				trimToNull(modelName), writeJson(generated));

			DashboardAiAdviceRow saved = dashboardDao.findAiAdvice(userId, date);
			if (saved == null) {
				throw new IllegalStateException("generated dashboard AI advice was not saved.");
			}
			return toResponse(saved, false, true);
		}
	}

	private AdviceInput buildInput(Long userId, LocalDate date) {
		requireUserId(userId);
		if (date == null) {
			throw new IllegalArgumentException("date is required.");
		}

		UserProfileResponse profile = userService.getProfileById(userId);
		if (profile == null) {
			throw new IllegalArgumentException("user not found.");
		}
		NutritionGoalResponse goal = nutritionGoalService.getGoal(userId);
		List<DietRow> rows = dietDao.findByUserIdAndDateRange(userId, date.minusDays(CONTEXT_DAYS - 1L), date);
		List<DayContext> days = rows.stream()
			.map(this::toDayContext)
			.filter(day -> day != null)
			.toList();

		ModelContext context = new ModelContext(
			date,
			new ProfileContext(ageAt(profile.getBirthDate(), date), profile.getGender(), profile.getHeight(),
				profile.getWeight(), profile.getTargetWeight(), profile.getActivityLevel(),
				profile.getHealthGoal(), trimToNull(profile.getAllergy())),
			new GoalContext(goal.calories(), goal.carbohydrate(), goal.protein(), goal.fat(), goal.sodium()),
			averageContext(days),
			days
		);
		String contextJson = writeJson(context);
		return new AdviceInput(sha256(contextJson), contextJson, days.size());
	}

	private DayContext toDayContext(DietRow row) {
		List<DietJsonEntry> entries = dietJsonService.readEntries(row.getConsumedFoods());
		List<FoodContext> foods = new ArrayList<>();
		Set<String> meals = new LinkedHashSet<>();
		double calories = 0;
		double carbohydrate = 0;
		double protein = 0;
		double fat = 0;
		double sodium = 0;

		for (DietJsonEntry entry : entries) {
			Map<String, Object> data = entry.data();
			if (data == null || Boolean.TRUE.equals(data.get("removed"))) {
				continue;
			}
			String name = text(data.get("name"));
			if (name == null) {
				continue;
			}
			Map<String, Object> nutrients = objectMap(data.get("nutrients"));
			double quantity = positiveNumber(data.get("quantity"), 1);
			calories += number(nutrients.get("calories")) * quantity;
			carbohydrate += number(nutrients.get("carbohydrate")) * quantity;
			protein += number(nutrients.get("protein")) * quantity;
			fat += number(nutrients.get("fat")) * quantity;
			sodium += number(nutrients.get("sodium")) * quantity;
			if (List.of("BREAKFAST", "LUNCH", "DINNER").contains(entry.time())) {
				meals.add(entry.time());
			}
			if (foods.size() < MAX_FOOD_NAMES_PER_DAY) {
				foods.add(new FoodContext(mealLabel(entry.time()), name, round1(quantity)));
			}
		}

		if (foods.isEmpty()) {
			return null;
		}
		return new DayContext(row.getDietDate(), meals.size(), foods, round1(calories), round1(carbohydrate),
			round1(protein), round1(fat), round1(sodium));
	}

	private AverageContext averageContext(List<DayContext> days) {
		if (days.isEmpty()) {
			return new AverageContext(0, 0, 0, 0, 0, 0);
		}
		return new AverageContext(
			days.size(),
			round1(days.stream().mapToDouble(DayContext::calories).average().orElse(0)),
			round1(days.stream().mapToDouble(DayContext::carbohydrate).average().orElse(0)),
			round1(days.stream().mapToDouble(DayContext::protein).average().orElse(0)),
			round1(days.stream().mapToDouble(DayContext::fat).average().orElse(0)),
			round1(days.stream().mapToDouble(DayContext::sodium).average().orElse(0))
		);
	}

	private StoredAdvice parseModelResponse(String raw) {
		String json = extractJson(raw);
		try {
			JsonNode node = objectMapper.readTree(json);
			String headline = trimToNull(node.path("headline").asText(null));
			List<String> evidence = stringList(node.path("evidence"), 3);
			List<String> actions = stringList(node.path("actions"), 3);
			if (headline == null || evidence.isEmpty() || actions.isEmpty()) {
				throw new IllegalStateException("dashboard AI response is missing required fields.");
			}
			return new StoredAdvice(headline, evidence, actions, DISCLAIMER);
		} catch (JsonProcessingException exception) {
			throw new IllegalStateException("dashboard AI response parse failed.", exception);
		}
	}

	private DashboardResponse.Advice toResponse(DashboardAiAdviceRow row, boolean stale, boolean canGenerate) {
		try {
			StoredAdvice stored = objectMapper.readValue(row.adviceJson(), StoredAdvice.class);
			return new DashboardResponse.Advice(true, stale, canGenerate, stored.headline(), stored.evidence(),
				stored.actions(), stored.disclaimer(), row.generatedAt());
		} catch (JsonProcessingException exception) {
			throw new IllegalStateException("stored dashboard AI advice parse failed.", exception);
		}
	}

	private DashboardResponse.Advice emptyAdvice(boolean canGenerate) {
		String action = canGenerate
			? "아래 버튼을 누르면 최근 7일 식단과 영양 목표를 AI가 분석합니다."
			: "최근 7일 식단을 먼저 기록하면 AI 분석을 시작할 수 있습니다.";
		return new DashboardResponse.Advice(false, false, canGenerate, "저장된 AI 식단 분석이 없어요.",
			List.of(), List.of(action), DISCLAIMER, null);
	}

	private boolean cacheMatches(DashboardAiAdviceRow row, AdviceInput input) {
		return PROMPT_VERSION.equals(row.promptVersion())
			&& input.hash().equals(row.inputHash())
			&& Objects.equals(trimToNull(modelName), trimToNull(row.modelName()));
	}

	private List<String> stringList(JsonNode node, int limit) {
		if (!node.isArray()) {
			return List.of();
		}
		List<String> result = new ArrayList<>();
		for (JsonNode item : node) {
			String value = trimToNull(item.asText(null));
			if (value != null) {
				result.add(value);
			}
			if (result.size() == limit) {
				break;
			}
		}
		return List.copyOf(result);
	}

	private String extractJson(String raw) {
		String value = trimToNull(raw);
		if (value == null) {
			throw new IllegalStateException("dashboard AI returned an empty response.");
		}
		int start = value.indexOf('{');
		int end = value.lastIndexOf('}');
		if (start < 0 || end < start) {
			throw new IllegalStateException("dashboard AI returned a non-JSON response.");
		}
		return value.substring(start, end + 1);
	}

	private String writeJson(Object value) {
		try {
			return objectMapper.writeValueAsString(value);
		} catch (JsonProcessingException exception) {
			throw new IllegalStateException("dashboard AI context serialization failed.", exception);
		}
	}

	private String sha256(String value) {
		try {
			MessageDigest digest = MessageDigest.getInstance("SHA-256");
			return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
		} catch (NoSuchAlgorithmException exception) {
			throw new IllegalStateException("SHA-256 is unavailable.", exception);
		}
	}

	private Integer ageAt(String birthDate, LocalDate date) {
		try {
			return birthDate == null ? null : Math.max(0, Period.between(LocalDate.parse(birthDate), date).getYears());
		} catch (RuntimeException exception) {
			return null;
		}
	}

	private String mealLabel(String mealType) {
		return switch (mealType == null ? "" : mealType) {
			case "BREAKFAST" -> "아침";
			case "LUNCH" -> "점심";
			case "DINNER" -> "저녁";
			case "SNACK" -> "간식";
			default -> "기타";
		};
	}

	@SuppressWarnings("unchecked")
	private Map<String, Object> objectMap(Object value) {
		return value instanceof Map<?, ?> map ? (Map<String, Object>) map : Map.of();
	}

	private double positiveNumber(Object value, double fallback) {
		double parsed = number(value);
		return parsed > 0 ? parsed : fallback;
	}

	private double number(Object value) {
		if (value instanceof Number number) {
			return number.doubleValue();
		}
		try {
			return value == null ? 0 : Double.parseDouble(String.valueOf(value));
		} catch (NumberFormatException exception) {
			return 0;
		}
	}

	private String text(Object value) {
		return value == null ? null : trimToNull(String.valueOf(value));
	}

	private String trimToNull(String value) {
		if (value == null) {
			return null;
		}
		String trimmed = value.trim();
		return trimmed.isEmpty() ? null : trimmed;
	}

	private double round1(double value) {
		return Math.round(value * 10.0) / 10.0;
	}

	private void requireUserId(Long userId) {
		if (userId == null || userId <= 0) {
			throw new IllegalArgumentException("userId is required.");
		}
	}

	private void requireApiKey() {
		if (apiKey == null || apiKey.isBlank()) {
			throw new IllegalArgumentException("AI 분석 기능이 설정되지 않았습니다.");
		}
	}

	private ChatClient.Builder requireChatClient() {
		ChatClient.Builder builder = chatClientBuilderProvider.getIfAvailable();
		if (builder == null) {
			throw new IllegalArgumentException("AI 분석 클라이언트가 설정되지 않았습니다.");
		}
		return builder;
	}

	private record AdviceInput(String hash, String contextJson, int recordedDays) {
	}

	private record StoredAdvice(String headline, List<String> evidence, List<String> actions, String disclaimer) {
	}

	private record ModelContext(LocalDate asOfDate, ProfileContext profile, GoalContext nutritionGoal,
		AverageContext recentAverage, List<DayContext> recentDays) {
	}

	private record ProfileContext(Integer age, String gender, Double height, Double weight, Double targetWeight,
		String activityLevel, String healthGoal, String allergy) {
	}

	private record GoalContext(Double calories, Double carbohydrate, Double protein, Double fat, Double sodium) {
	}

	private record AverageContext(int recordedDays, double calories, double carbohydrate, double protein,
		double fat, double sodium) {
	}

	private record DayContext(LocalDate date, int mainMealCount, List<FoodContext> foods, double calories,
		double carbohydrate, double protein, double fat, double sodium) {
	}

	private record FoodContext(String meal, String name, double quantity) {
	}
}
