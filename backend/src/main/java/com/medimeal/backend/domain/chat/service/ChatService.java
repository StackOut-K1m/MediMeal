package com.medimeal.backend.domain.chat.service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.medimeal.backend.domain.chat.dto.ChatOption;
import com.medimeal.backend.domain.chat.dto.ChatRequest;
import com.medimeal.backend.domain.chat.dto.ChatResponse;
import com.medimeal.backend.domain.diet.dto.AddDietFoodRequest;
import com.medimeal.backend.domain.diet.dto.AddDietMedicationRequest;
import com.medimeal.backend.domain.diet.dto.DietJsonEntry;
import com.medimeal.backend.domain.diet.dto.DietResponse;
import com.medimeal.backend.domain.diet.service.DietService;
import com.medimeal.backend.domain.food.dto.FoodSummaryResponse;
import com.medimeal.backend.domain.food.service.FoodService;
import com.medimeal.backend.domain.medication.dto.MedicationSnapshot;
import com.medimeal.backend.domain.medication.service.MedicationService;
import com.medimeal.backend.domain.user.dto.UpdateProfileRequest;
import com.medimeal.backend.domain.user.dto.UserProfileResponse;
import com.medimeal.backend.domain.user.service.UserService;

/**
 * 사용자 문장을 조회 질문 또는 변경 명령으로 분류하고 기존 도메인 서비스를 조합한다.
 * AI는 의도와 후보값만 만들며, 데이터 변경은 서버 검증과 사용자 확인을 거친 뒤 실행한다.
 */
@Service
public class ChatService {

	// 챗봇 느림 원인 추적용. AI 호출(의도분석·답변)과 컨텍스트 조회에 걸린 시간을 ms 단위로 남긴다.
	private static final Logger log = LoggerFactory.getLogger(ChatService.class);

	private static final String READONLY_PROMPT = """
		너는 MediMeal의 건강 루틴 상담 챗봇이다.
		반드시 한국어로 답한다.
		사용자의 MediMeal 기록만 근거로 설명하고, 기록이 부족하면 부족하다고 말한다.
		질병을 진단하지 않는다.
		약의 시작, 중단, 변경을 지시하지 않는다.
		약이나 건강 위험 가능성이 있으면 의사나 약사 상담을 권한다.
		이번 답변에서는 데이터 조회와 설명만 수행한다.
		답변은 짧고 분명하게 작성한다.
		가능하면 1~3문장으로 답한다.
		한 문장에 한 핵심만 담고 군더더기 표현은 생략한다.
		목록이 필요하면 최대 3개까지만 제시한다.
		추가 정보가 꼭 필요할 때만 한 가지 질문으로 짧게 되묻는다.
		""";

	private static final String INTENT_PROMPT = """
		너는 MediMeal 사용자 기록 명령 분석기다.
		반드시 JSON 하나만 출력한다.
		설명, 코드블록, 마크다운 없이 JSON만 출력한다.

		허용 작업:
		- add_food
		- delete_food
		- add_medication
		- delete_medication
		- update_height
		- update_weight
		- update_activity_level
		- update_health_goal
		- update_allergy
		- clear_allergy

		판단 규칙:
		- 사용자가 식단/복약 기록을 추가/삭제하거나 프로필을 수정/삭제하려는 의도면 mode를 "write"로 둔다.
		- 그 외 질문/상담/조회는 mode를 "read"로 둔다.
		- 한 문장에 여러 작업이 섞이면 multiple을 true로 둔다.
		- 날짜가 없으면 date는 null로 둔다.
		- mealType은 BREAKFAST, LUNCH, DINNER, SNACK 중 하나만 사용한다.
		- quantity는 음식 '인분(개)' 단위의 숫자다. 예: "두 개" → 2, "반 개" → 0.5, "1.5인분" → 1.5.
		- 그램(g), 킬로그램(kg), 밀리리터(ml), 리터(l) 같은 무게·부피 단위로만 말하면, 임의로 개수로 환산하지 말고 quantity는 null로 둔다.
		- 수량이 없으면 quantity는 null로 둔다.
		- 음식명/약명은 최대한 짧게 추출한다.
		- 약 복용 시각은 time, 복용량은 dosage에 넣는다.
		- 키/몸무게 숫자는 profileNumber에 넣는다.
		- 활동량/건강 목표/알레르기 값은 profileValue에 넣는다.
		- 알레르기 삭제 요청이면 action은 clear_allergy로 둔다.

		JSON 스키마:
		{
		  "mode": "read" | "write",
		  "action": "add_food" | "delete_food" | "add_medication" | "delete_medication" | "update_height" | "update_weight" | "update_activity_level" | "update_health_goal" | "update_allergy" | "clear_allergy" | "unknown",
		  "date": "YYYY-MM-DD" | null,
		  "foodName": string | null,
		  "medicationName": string | null,
		  "mealType": "BREAKFAST" | "LUNCH" | "DINNER" | "SNACK" | null,
		  "quantity": number | null,
		  "time": string | null,
		  "dosage": string | null,
		  "profileValue": string | null,
		  "profileNumber": number | null,
		  "entryHint": string | null,
		  "multiple": boolean
		}
		""";

	private static final long PENDING_TTL_SECONDS = 300L;
	// 무게 입력(예: "50g", "1.5kg", "200 그램")을 인식한다. kg/킬로는 g으로 환산한다.
	private static final Pattern GRAM_PATTERN = Pattern.compile(
		"(\\d+(?:\\.\\d+)?)\\s*(kg|킬로그램|킬로|g|그램|그람|gram)", Pattern.CASE_INSENSITIVE);
	private static final Pattern MEDICATION_TOKEN_PATTERN = Pattern.compile("[A-Za-z0-9가-힣]+");
	private static final Pattern HANGUL_TOKEN_PATTERN = Pattern.compile("[가-힣]{2,}");
	private static final Map<String, String> MEDICATION_ALIASES = Map.of(
		"aspirin", "아스피린",
		"tylenol", "타이레놀",
		"acetaminophen", "아세트아미노펜",
		"ibuprofen", "이부프로펜",
		"advil", "애드빌",
		"eve", "이브",
		"panadol", "파나돌"
	);

	private final ObjectProvider<ChatClient.Builder> chatClientBuilderProvider;
	private final DietService dietService;
	private final FoodService foodService;
	private final MedicationService medicationService;
	private final UserService userService;
	private final ObjectMapper objectMapper;
	private final String apiKey;
	// 확인 대화는 서버 메모리에만 5분간 유지된다. 재시작·다중 인스턴스 환경에서는 공유되지 않는다.
	private final Map<Long, PendingAction> pendingActions = new ConcurrentHashMap<>();

	public ChatService(
		ObjectProvider<ChatClient.Builder> chatClientBuilderProvider,
		DietService dietService,
		FoodService foodService,
		MedicationService medicationService,
		UserService userService,
		ObjectMapper objectMapper,
		@Value("${medimeal.chat.api-key:}") String apiKey
	) {
		this.chatClientBuilderProvider = chatClientBuilderProvider;
		this.dietService = dietService;
		this.foodService = foodService;
		this.medicationService = medicationService;
		this.userService = userService;
		this.objectMapper = objectMapper;
		this.apiKey = apiKey;
	}

	public ChatResponse answer(ChatRequest request) {
		long totalStart = System.currentTimeMillis();
		requireRequest(request);
		Long userId = request.userId();
		String message = requireMessage(request.message());
		LocalDate baseDate = request.date() == null ? LocalDate.now() : request.date();
		requireApiKey();

		try {
			// 진행 중인 확인 절차가 있으면 새 의도 분석보다 해당 상태 전이를 우선한다.
			PendingAction pendingAction = pendingActions.get(userId);
			if (pendingAction != null) {
				if (pendingAction.isExpired()) {
					pendingActions.remove(userId);
					return new ChatResponse("이전 확인 요청이 만료되었어요. 다시 말씀해 주세요.");
				}
				return handlePendingAction(userId, pendingAction, message);
			}

			ChatResponse faqShortcutResponse = handleFaqShortcutV3(userId, baseDate, message);
			if (faqShortcutResponse != null) {
				return faqShortcutResponse;
			}

			IntentAnalysis intent = analyzeIntent(baseDate, message);
			if (!"write".equals(intent.mode()) || "unknown".equals(intent.action())) {
				return answerReadOnly(userId, baseDate, message);
			}

			if (intent.multiple()) {
				return new ChatResponse("한 번에 하나의 작업만 처리할 수 있어요. 먼저 하나만 말씀해 주세요.");
			}

			return handleWriteIntent(userId, baseDate, intent);
		} finally {
			log.info("[chat-timing] answer total userId={} totalMs={}", userId, System.currentTimeMillis() - totalStart);
		}
	}

	private ChatResponse answerReadOnly(Long userId, LocalDate date, String message) {
		long contextStart = System.currentTimeMillis();
		String context = dietService.buildContext(userId, date);
		long contextMs = System.currentTimeMillis() - contextStart;

		long aiStart = System.currentTimeMillis();
		String answer = requireChatClient().build()
			.prompt()
			.system(READONLY_PROMPT)
			.user(buildReadOnlyPrompt(date, context, message))
			.call()
			.content();
		long aiMs = System.currentTimeMillis() - aiStart;
		log.info("[chat-timing] answerReadOnly userId={} contextBuildMs={} aiCallMs={}", userId, contextMs, aiMs);

		return new ChatResponse(answer == null || answer.isBlank()
			? "답변을 만들지 못했어요. 다시 시도해 주세요."
			: answer.trim());
	}

	private ChatResponse handleFaqShortcutV2(String message) {
		if (message == null || message.isBlank()) {
			return null;
		}

		String normalized = message.replace(" ", "");
		boolean mentionsRecordTarget = normalized.contains("음식")
			|| normalized.contains("식단")
			|| normalized.contains("약")
			|| normalized.contains("약물")
			|| normalized.contains("복약");
		boolean asksAdd = normalized.contains("기록하기")
			|| normalized.contains("기록추가")
			|| normalized.contains("추가하기")
			|| normalized.contains("등록하기");
		boolean asksDelete = normalized.contains("삭제하기")
			|| normalized.contains("기록삭제")
			|| normalized.contains("삭제")
			|| normalized.contains("제거");

		if (mentionsRecordTarget && asksAdd && !asksDelete) {
			return new ChatResponse("무엇을 기록할까요? 음식 이름이나 약 이름을 알려 주세요.");
		}
		if (mentionsRecordTarget && asksDelete) {
			return new ChatResponse("무엇을 삭제할까요? 음식 이름이나 약 이름을 알려 주세요.");
		}
		return null;
	}

	private ChatResponse handleFaqShortcutV3(Long userId, LocalDate baseDate, String message) {
		ChatResponse shortcut = handleFaqShortcutV2(message);
		if (shortcut == null) {
			return null;
		}

		String normalized = message.replace(" ", "");
		boolean asksDelete = normalized.contains("삭제하기")
			|| normalized.contains("기록삭제")
			|| normalized.contains("삭제")
			|| normalized.contains("제거");
		if (asksDelete) {
			pendingActions.put(userId, PendingAction.forIntentBridge("faq_delete", baseDate));
		} else {
			pendingActions.put(userId, PendingAction.forIntentBridge("faq_add", baseDate));
		}
		return shortcut;
	}

	private ChatResponse handleWriteIntent(Long userId, LocalDate baseDate, IntentAnalysis intent) {
		LocalDate actionDate = parseDateOrDefault(intent.date(), baseDate);
		return switch (intent.action()) {
			case "add_food" -> prepareAddFood(userId, actionDate, intent);
			case "delete_food" -> prepareDeleteFood(userId, actionDate, intent);
			case "add_medication" -> prepareAddMedication(userId, actionDate, intent);
			case "delete_medication" -> prepareDeleteMedication(userId, actionDate, intent);
			case "update_height", "update_weight", "update_activity_level", "update_health_goal",
				"update_allergy", "clear_allergy" -> prepareProfileUpdate(userId, intent);
			default -> answerReadOnly(userId, baseDate, intent.rawMessage());
		};
	}

	private ChatResponse prepareProfileUpdate(Long userId, IntentAnalysis intent) {
		UserProfileResponse profile = userService.getProfileById(userId);
		if (profile == null) {
			return new ChatResponse("프로필 정보를 먼저 불러오지 못했어요. 잠시 후 다시 시도해 주세요.");
		}

		return switch (intent.action()) {
			case "update_height" -> prepareNumericProfileUpdate(userId, "height", "키", intent.profileNumber(), intent.rawMessage());
			case "update_weight" -> prepareNumericProfileUpdate(userId, "weight", "몸무게", intent.profileNumber(), intent.rawMessage());
			case "update_activity_level" -> prepareActivityLevelUpdate(userId, intent.profileValue(), intent.rawMessage());
			case "update_health_goal" -> prepareHealthGoalUpdate(userId, intent.profileValue(), intent.rawMessage());
			case "update_allergy" -> prepareAllergyUpdate(userId, intent.profileValue());
			case "clear_allergy" -> {
				if (profile.getAllergy() == null || profile.getAllergy().isBlank()) {
					yield new ChatResponse("현재 등록된 알레르기 정보가 없어요.");
				}
				PendingAction pending = PendingAction.forProfileConfirmation("clear_allergy", "알레르기", "allergy", null);
				pendingActions.put(userId, pending);
				yield confirmationResponse("확인할게요. 알레르기 정보를 비울까요?");
			}
			default -> new ChatResponse("처리할 수 없는 프로필 요청이에요.");
		};
	}

	private ChatResponse prepareAddFood(Long userId, LocalDate actionDate, IntentAnalysis intent) {
		String foodName = normalizeIntentFoodName(intent.foodName(), intent.rawMessage());
		if (foodName == null) {
			return new ChatResponse("무엇을 기록할까요? 음식 이름을 알려 주세요.");
		}

		// 무게(g) 입력이면 개수 대신 그램으로 기록한다(저장 시 servingWeight로 환산).
		Double grams = extractGrams(intent.rawMessage());
		Double quantity = grams != null ? null : defaultQuantity(intent.quantity());
		List<FoodSummaryResponse> candidates = searchFoods(foodName);
		if (candidates.isEmpty()) {
			PendingAction pending = PendingAction.forNameRetry("add_food", actionDate, null,
				resolveMealType(intent.mealType(), intent.rawMessage()), defaultQuantity(intent.quantity()), null, null);
			pendingActions.put(userId, pending);
			return new ChatResponse("'" + foodName + "' 음식을 찾지 못했어요. 음식 이름을 다시 알려 주세요.");
		}
		String mealType = resolveMealType(intent.mealType(), intent.rawMessage());
		if (candidates.size() > 1) {
			PendingAction pending = PendingAction.forFoodChoice("add_food", actionDate, foodName, mealType,
				quantity, grams, toFoodCandidates(candidates));
			pendingActions.put(userId, pending);
			return responseWithOptions("음식을 선택해 주세요.", toChatOptions(pending.candidates()));
		}

		FoodSummaryResponse selected = candidates.get(0);
		if (mealType == null) {
			PendingAction pending = PendingAction.forMealChoice("add_food", actionDate, selected.name(),
				selected.foodId(), quantity, grams);
			pendingActions.put(userId, pending);
			return responseWithOptions("끼니를 선택해 주세요.", mealTypeOptions());
		}

		PendingAction pending = PendingAction.forConfirmation("add_food", actionDate, selected.name(),
			selected.foodId(), mealType, quantity, grams, null, null, null, null);
		pendingActions.put(userId, pending);
		return confirmationResponse("확인할게요. " + formatDate(actionDate) + " " + mealTypeLabel(mealType) + "에 "
			+ selected.name() + " " + formatFoodAmount(pending) + "를 기록할까요?");
	}

	private ChatResponse prepareDeleteFood(Long userId, LocalDate actionDate, IntentAnalysis intent) {
		DietResponse diet = dietService.getDiet(userId, actionDate);
		List<EntryCandidate> candidates = findFoodEntries(diet, trimToNull(intent.foodName()), intent.rawMessage());
		if (candidates.isEmpty()) {
			return new ChatResponse(formatDate(actionDate) + " 식단에서 삭제할 음식 기록을 찾지 못했어요.");
		}
		if (candidates.size() > 1) {
			PendingAction pending = PendingAction.forEntryChoice("delete_food", actionDate,
				trimToNull(intent.foodName()), toEntryCandidates(candidates));
			pendingActions.put(userId, pending);
			return responseWithOptions("삭제할 음식을 선택해 주세요.", toChatOptions(pending.candidates()));
		}

		EntryCandidate selected = candidates.get(0);
		PendingAction pending = PendingAction.forConfirmation("delete_food", actionDate, selected.name(),
			null, selected.mealType(), null, null, null, null, selected.entryId(), null);
		pendingActions.put(userId, pending);
		return confirmationResponse("확인할게요. " + formatDate(actionDate) + " " + mealTypeLabel(selected.mealType())
			+ "의 " + selected.name() + " 기록을 삭제할까요?");
	}

	private ChatResponse prepareAddMedication(Long userId, LocalDate actionDate, IntentAnalysis intent) {
		String medicationName = normalizeIntentMedicationName(intent.medicationName(), intent.rawMessage());
		if (medicationName == null) {
			return new ChatResponse("무엇을 기록할까요? 약 이름을 알려 주세요.");
		}

		List<MedicationSnapshot> candidates = searchMedications(medicationName);
		if (candidates.isEmpty()) {
			PendingAction pending = PendingAction.forNameRetry("add_medication", actionDate, null, null,
				null, trimToNull(intent.time()), trimToNull(intent.dosage()));
			pendingActions.put(userId, pending);
			return new ChatResponse("'" + medicationName + "' 약을 찾지 못했어요. 약 이름을 다시 알려 주세요.");
		}
		if (candidates.size() > 1) {
			PendingAction pending = PendingAction.forMedicationChoice("add_medication", actionDate,
				medicationName, trimToNull(intent.time()), trimToNull(intent.dosage()), toMedicationCandidates(candidates));
			pendingActions.put(userId, pending);
			return responseWithOptions("약을 선택해 주세요.", toChatOptions(pending.candidates()));
		}

		MedicationSnapshot selected = candidates.get(0);
		PendingAction pending = PendingAction.forConfirmation("add_medication", actionDate,
			selected.getItemName(), null, null, null, null, trimToNull(intent.time()), trimToNull(intent.dosage()),
			null, selected.getItemSeq());
		pendingActions.put(userId, pending);
		return confirmationResponse("확인할게요. " + formatDate(actionDate) + "에 " + selected.getItemName()
			+ buildMedicationSuffix(pending) + " 기록을 추가할까요?");
	}

	private ChatResponse prepareDeleteMedication(Long userId, LocalDate actionDate, IntentAnalysis intent) {
		DietResponse diet = dietService.getDiet(userId, actionDate);
		List<EntryCandidate> candidates = findMedicationEntries(diet, trimToNull(intent.medicationName()), intent.rawMessage());
		if (candidates.isEmpty()) {
			return new ChatResponse(formatDate(actionDate) + " 복약 기록에서 삭제할 항목을 찾지 못했어요.");
		}
		if (candidates.size() > 1) {
			PendingAction pending = PendingAction.forEntryChoice("delete_medication", actionDate,
				trimToNull(intent.medicationName()), toEntryCandidates(candidates));
			pendingActions.put(userId, pending);
			return responseWithOptions("삭제할 약을 선택해 주세요.", toChatOptions(pending.candidates()));
		}

		EntryCandidate selected = candidates.get(0);
		PendingAction pending = PendingAction.forConfirmation("delete_medication", actionDate, selected.name(),
			null, selected.mealType(), null, null, null, null, selected.entryId(), null);
		pendingActions.put(userId, pending);
		return confirmationResponse("확인할게요. " + formatDate(actionDate) + " "
			+ timeLabel(selected.mealType()) + "의 " + selected.name() + " 복약 기록을 삭제할까요?");
	}

	private ChatResponse handlePendingAction(Long userId, PendingAction pendingAction, String message) {
		if (pendingAction.stage() == PendingStage.CONFIRMATION) {
			if (isNegative(message)) {
				pendingActions.remove(userId);
				return new ChatResponse("알겠어요. 이번 요청은 취소했어요.");
			}
			if (!isPositive(message)) {
				return confirmationResponse("확인 또는 취소 버튼을 눌러 주세요.");
			}
			pendingActions.remove(userId);
			return executePendingAction(userId, pendingAction);
		}

		return switch (pendingAction.clarificationType()) {
			case "intent_bridge" -> resolveIntentBridge(userId, pendingAction, message);
			case "name_retry" -> resolveNameRetry(userId, pendingAction, message);
			case "meal" -> resolveMealClarification(userId, pendingAction, message);
			case "food_choice" -> resolveFoodChoice(userId, pendingAction, message);
			case "medication_choice" -> resolveMedicationChoice(userId, pendingAction, message);
			case "entry_choice" -> resolveEntryChoice(userId, pendingAction, message);
			case "activity_level" -> resolveActivityLevelChoice(userId, pendingAction, message);
			case "health_goal" -> resolveHealthGoalChoice(userId, pendingAction, message);
			case "profile_value" -> resolveProfileValue(userId, pendingAction, message);
			default -> new ChatResponse("한 번만 더 알려 주세요.");
		};
	}

	private ChatResponse resolveIntentBridge(Long userId, PendingAction pendingAction, String message) {
		String normalizedMessage = trimToNull(message);
		if (normalizedMessage == null) {
			return new ChatResponse("무엇을 처리할지 알려 주세요.");
		}

		pendingActions.remove(userId);
		LocalDate actionDate = pendingAction.date() == null ? LocalDate.now() : pendingAction.date();
		IntentAnalysis analyzed = analyzeIntent(actionDate, normalizedMessage);
		if ("write".equals(analyzed.mode()) && !"unknown".equals(analyzed.action())) {
			return handleWriteIntent(userId, actionDate, analyzed);
		}

		String bridgeAction = "faq_delete".equals(pendingAction.action())
			? (looksLikeMedicationMessage(normalizedMessage) ? "delete_medication" : "delete_food")
			: (looksLikeMedicationMessage(normalizedMessage) ? "add_medication" : "add_food");
		String foodName = normalizeIntentFoodName(analyzed.foodName(), normalizedMessage);
		String medicationName = normalizeIntentMedicationName(analyzed.medicationName(), normalizedMessage);

		IntentAnalysis forcedIntent = new IntentAnalysis(
			"write",
			bridgeAction,
			actionDate.toString(),
			bridgeAction.endsWith("food") ? foodName : null,
			bridgeAction.endsWith("medication") ? medicationName : null,
			resolveMealType(analyzed.mealType(), normalizedMessage),
			analyzed.quantity() != null ? analyzed.quantity() : extractPortionQuantity(normalizedMessage),
			analyzed.time(),
			analyzed.dosage(),
			null,
			null,
			null,
			false,
			normalizedMessage
		);
		return handleWriteIntent(userId, actionDate, forcedIntent);
	}

	private ChatResponse resolveNameRetry(Long userId, PendingAction pendingAction, String message) {
		String retryName = trimToNull(message);
		if (retryName == null) {
			return new ChatResponse("이름을 다시 알려 주세요.");
		}

		pendingActions.remove(userId);
		IntentAnalysis retryIntent = switch (pendingAction.action()) {
			case "add_food" -> new IntentAnalysis(
				"write",
				"add_food",
				pendingAction.date() == null ? null : pendingAction.date().toString(),
				retryName,
				null,
				pendingAction.mealType(),
				pendingAction.quantity(),
				null,
				null,
				null,
				null,
				null,
				false,
				message
			);
			case "add_medication" -> new IntentAnalysis(
				"write",
				"add_medication",
				pendingAction.date() == null ? null : pendingAction.date().toString(),
				null,
				retryName,
				null,
				null,
				pendingAction.time(),
				pendingAction.dosage(),
				null,
				null,
				null,
				false,
				message
			);
			default -> null;
		};

		if (retryIntent == null) {
			return new ChatResponse("다시 시도해 주세요.");
		}
		return handleWriteIntent(userId, pendingAction.date(), retryIntent);
	}

	private ChatResponse resolveMealClarification(Long userId, PendingAction pendingAction, String message) {
		String mealType = resolveMealType(null, message);
		if (mealType == null) {
			return new ChatResponse("끼니를 선택해 주세요.");
		}

		PendingAction next = pendingAction.withMealType(mealType)
			.withClarificationType(null)
			.withStage(PendingStage.CONFIRMATION)
			.refreshExpiry();
		pendingActions.put(userId, next);
		return new ChatResponse("확인할게요. " + formatDate(next.date()) + " " + mealTypeLabel(mealType) + "에 "
			+ next.targetName() + " " + formatFoodAmount(next) + "를 기록할까요?");
	}

	private ChatResponse resolveFoodChoice(Long userId, PendingAction pendingAction, String message) {
		CandidateOption selected = selectCandidate(pendingAction.candidates(), message);
		if (selected == null) {
			List<FoodSummaryResponse> newCandidates = searchFoods(message);
			if (newCandidates.isEmpty()) {
				return new ChatResponse("음식 후보를 찾지 못했어요. 번호나 이름을 알려 주세요.");
			}
			if (newCandidates.size() > 1) {
				PendingAction next = pendingAction.withCandidates(toFoodCandidates(newCandidates)).refreshExpiry();
				pendingActions.put(userId, next);
					return responseWithOptions("음식을 선택해 주세요.", toChatOptions(next.candidates()));
			}
			selected = toFoodCandidates(newCandidates).get(0);
		}

		if (pendingAction.mealType() == null) {
			PendingAction next = pendingAction.withFoodSelection(selected.id(), selected.label())
				.withCandidates(List.of())
				.withClarificationType("meal")
				.refreshExpiry();
			pendingActions.put(userId, next);
			return responseWithOptions("끼니를 선택해 주세요.", mealTypeOptions());
		}

		PendingAction next = pendingAction.withFoodSelection(selected.id(), selected.label())
			.withCandidates(List.of())
			.withClarificationType(null)
			.withStage(PendingStage.CONFIRMATION)
			.refreshExpiry();
		pendingActions.put(userId, next);
		return confirmationResponse("확인할게요. " + formatDate(next.date()) + " "
			+ mealTypeLabel(next.mealType()) + "에 " + next.targetName() + " "
			+ formatFoodAmount(next) + "를 기록할까요?");
	}

	private ChatResponse resolveMedicationChoice(Long userId, PendingAction pendingAction, String message) {
		CandidateOption selected = selectCandidate(pendingAction.candidates(), message);
		if (selected == null) {
			List<MedicationSnapshot> newCandidates = searchMedications(message);
			if (newCandidates.isEmpty()) {
				return new ChatResponse("약 후보를 찾지 못했어요. 번호나 이름을 알려 주세요.");
			}
			if (newCandidates.size() > 1) {
				PendingAction next = pendingAction.withCandidates(toMedicationCandidates(newCandidates)).refreshExpiry();
				pendingActions.put(userId, next);
					return responseWithOptions("약을 선택해 주세요.", toChatOptions(next.candidates()));
			}
			selected = toMedicationCandidates(newCandidates).get(0);
		}

		PendingAction next = pendingAction.withMedicationSelection(selected.id(), selected.label())
			.withCandidates(List.of())
			.withClarificationType(null)
			.withStage(PendingStage.CONFIRMATION)
			.refreshExpiry();
		pendingActions.put(userId, next);
		return confirmationResponse("확인할게요. " + formatDate(next.date()) + "에 " + next.targetName()
			+ buildMedicationSuffix(next) + " 기록을 추가할까요?");
	}

	private ChatResponse resolveEntryChoice(Long userId, PendingAction pendingAction, String message) {
		CandidateOption selected = selectCandidate(pendingAction.candidates(), message);
		if (selected == null) {
			return new ChatResponse("번호나 이름을 다시 알려 주세요.");
		}

		PendingAction next = pendingAction.withEntrySelection(selected.id(), selected.label(), selected.extra())
			.withCandidates(List.of())
			.withClarificationType(null)
			.withStage(PendingStage.CONFIRMATION)
			.refreshExpiry();
		pendingActions.put(userId, next);

		if ("delete_food".equals(next.action())) {
			return confirmationResponse("확인할게요. " + formatDate(next.date()) + " " + mealTypeLabel(next.mealType())
				+ "의 " + next.targetName() + " 기록을 삭제할까요?");
		}
		return confirmationResponse("확인할게요. " + formatDate(next.date()) + " " + timeLabel(next.mealType())
			+ "의 " + next.targetName() + " 복약 기록을 삭제할까요?");
	}

	private ChatResponse resolveActivityLevelChoice(Long userId, PendingAction pendingAction, String message) {
		String activityLevel = resolveActivityLevel(pendingAction.profileValue(), message);
		if (activityLevel == null) {
			return responseWithOptions("활동량 버튼 중 하나를 선택해 주세요.", activityLevelOptions());
		}

		PendingAction next = pendingAction.withProfileValue(activityLevel)
			.withClarificationType(null)
			.withStage(PendingStage.CONFIRMATION)
			.refreshExpiry();
		pendingActions.put(userId, next);
		return confirmationResponse("확인할게요. 활동량을 " + activityLevelLabel(activityLevel) + "(으)로 변경할까요?");
	}

	private ChatResponse resolveHealthGoalChoice(Long userId, PendingAction pendingAction, String message) {
		String healthGoal = resolveHealthGoal(pendingAction.profileValue(), message);
		if (healthGoal == null) {
			return responseWithOptions("건강 목표 버튼 중 하나를 선택해 주세요.", healthGoalOptions());
		}

		PendingAction next = pendingAction.withProfileValue(healthGoal)
			.withClarificationType(null)
			.withStage(PendingStage.CONFIRMATION)
			.refreshExpiry();
		pendingActions.put(userId, next);
		return confirmationResponse("확인할게요. 건강 목표를 " + healthGoalLabel(healthGoal) + "(으)로 변경할까요?");
	}

	private ChatResponse resolveProfileValue(Long userId, PendingAction pendingAction, String message) {
		return switch (pendingAction.profileField()) {
			case "height" -> resolveNumericProfileValue(userId, pendingAction, extractNumericValue(message));
			case "weight" -> resolveNumericProfileValue(userId, pendingAction, extractNumericValue(message));
			case "allergy" -> resolveAllergyValue(userId, pendingAction, message);
			default -> new ChatResponse("값을 다시 알려 주세요.");
		};
	}

	private ChatResponse resolveNumericProfileValue(Long userId, PendingAction pendingAction, Double numericValue) {
		Double validated = validateProfileNumber(pendingAction.profileField(), numericValue);
		if (validated == null) {
			return new ChatResponse(profileNumericGuide(pendingAction.profileField()));
		}

		PendingAction next = pendingAction.withProfileValue(formatProfileNumber(validated))
			.withClarificationType(null)
			.withStage(PendingStage.CONFIRMATION)
			.refreshExpiry();
		pendingActions.put(userId, next);
		return confirmationResponse("확인할게요. " + pendingAction.targetName() + "를 "
			+ formatProfileNumber(validated) + profileUnit(pendingAction.profileField()) + "(으)로 변경할까요?");
	}

	private ChatResponse resolveAllergyValue(Long userId, PendingAction pendingAction, String message) {
		String allergy = trimToNull(message);
		if (allergy == null) {
			return new ChatResponse("알레르기 내용을 알려 주세요.");
		}

		PendingAction next = pendingAction.withProfileValue(allergy)
			.withClarificationType(null)
			.withStage(PendingStage.CONFIRMATION)
			.refreshExpiry();
		pendingActions.put(userId, next);
		return confirmationResponse("확인할게요. 알레르기 정보를 '" + allergy + "'(으)로 변경할까요?");
	}

	private ChatResponse executePendingAction(Long userId, PendingAction pendingAction) {
		// 쓰기 작업은 이 지점에서만 기존 서비스 계층을 통해 실행한다.
		return switch (pendingAction.action()) {
			case "add_food" -> {
				Double grams = pendingAction.grams();
				// 무게는 GRAM, 개수는 COUNT 단위로 명시해 저장한다(legacy quantity 경로는 개수를 100g 단위로 오해석함).
				Double amount = grams != null ? grams : defaultQuantity(pendingAction.quantity());
				String amountUnit = grams != null ? "GRAM" : "COUNT";
				dietService.addFood(userId, new AddDietFoodRequest(
					pendingAction.date(),
					pendingAction.foodId(),
					pendingAction.mealType(),
					null,
					null,
					amount,
					amountUnit
				));
				yield new ChatResponse(formatDate(pendingAction.date()) + " " + mealTypeLabel(pendingAction.mealType())
					+ "에 " + pendingAction.targetName() + " " + formatFoodAmount(pendingAction) + "를 기록했어요.");
			}
			case "delete_food" -> {
				dietService.deleteFood(userId, pendingAction.date(), pendingAction.entryId());
				yield new ChatResponse(formatDate(pendingAction.date()) + " 식단에서 " + pendingAction.targetName()
					+ " 기록을 삭제했어요.");
			}
			case "add_medication" -> {
				dietService.addMedication(userId, new AddDietMedicationRequest(
					pendingAction.date(),
					pendingAction.itemSeq(),
					pendingAction.time(),
					pendingAction.dosage(),
					null
				));
				yield new ChatResponse(formatDate(pendingAction.date()) + "에 " + pendingAction.targetName()
					+ " 복약 기록을 추가했어요.");
			}
			case "delete_medication" -> {
				dietService.deleteMedication(userId, pendingAction.date(), pendingAction.entryId());
				yield new ChatResponse(formatDate(pendingAction.date()) + " 복약 기록에서 " + pendingAction.targetName()
					+ "을(를) 삭제했어요.");
			}
			case "update_height", "update_weight", "update_activity_level", "update_health_goal", "update_allergy",
				"clear_allergy" -> executeProfileUpdate(userId, pendingAction);
			default -> new ChatResponse("실행할 수 없는 요청이에요.");
		};
	}

	private ChatResponse executeProfileUpdate(Long userId, PendingAction pendingAction) {
		UserProfileResponse currentProfile = userService.getProfileById(userId);
		if (currentProfile == null) {
			return new ChatResponse("프로필 정보를 찾지 못해서 변경을 진행하지 못했어요.");
		}

		UpdateProfileRequest updateRequest = buildProfileUpdateRequest(userId, currentProfile);
		switch (pendingAction.action()) {
			case "update_height" -> updateRequest.setHeight(Double.valueOf(pendingAction.profileValue()));
			case "update_weight" -> updateRequest.setWeight(Double.valueOf(pendingAction.profileValue()));
			case "update_activity_level" -> updateRequest.setActivityLevel(pendingAction.profileValue());
			case "update_health_goal" -> updateRequest.setHealthGoal(pendingAction.profileValue());
			case "update_allergy" -> updateRequest.setAllergy(pendingAction.profileValue());
			case "clear_allergy" -> updateRequest.setAllergy(null);
			default -> {
				return new ChatResponse("실행할 수 없는 프로필 요청이에요.");
			}
		}

		userService.updateProfile(updateRequest);
		return new ChatResponse(buildProfileUpdatedMessage(pendingAction));
	}

	private IntentAnalysis analyzeIntent(LocalDate baseDate, String message) {
		long aiStart = System.currentTimeMillis();
		String raw = requireChatClient().build()
			.prompt()
			.system(INTENT_PROMPT)
			.user(buildIntentPrompt(baseDate, message))
			.call()
			.content();
		log.info("[chat-timing] analyzeIntent aiCallMs={}", System.currentTimeMillis() - aiStart);

		if (raw == null || raw.isBlank()) {
			return new IntentAnalysis("read", "unknown", null, null, null, null, null, null, null, null, null, null, false, message);
		}

		try {
			JsonNode node = objectMapper.readTree(raw);
			return new IntentAnalysis(
				textValue(node, "mode", "read"),
				textValue(node, "action", "unknown"),
				nullableText(node, "date"),
				nullableText(node, "foodName"),
				normalizeIntentMedicationName(nullableText(node, "medicationName"), message),
				nullableText(node, "mealType"),
				numberValue(node, "quantity"),
				nullableText(node, "time"),
				nullableText(node, "dosage"),
				nullableText(node, "profileValue"),
				numberValue(node, "profileNumber"),
				nullableText(node, "entryHint"),
				node.path("multiple").asBoolean(false),
				message
			);
		} catch (JsonProcessingException exception) {
			// 모델 출력이 계약(JSON 스키마)을 어기면 안전하게 조회 모드로 되돌린다.
			return new IntentAnalysis("read", "unknown", null, null, null, null, null, null, null, null, null, null, false, message);
		}
	}

	private ChatResponse prepareNumericProfileUpdate(Long userId, String field, String label, Double profileNumber, String rawMessage) {
		Double validated = validateProfileNumber(field, profileNumber != null ? profileNumber : extractNumericValue(rawMessage));
		if (validated == null) {
			PendingAction pending = PendingAction.forProfileValueInput(actionForField(field), label, field);
			pendingActions.put(userId, pending);
			return new ChatResponse(profileNumericGuide(field));
		}

		PendingAction pending = PendingAction.forProfileConfirmation(actionForField(field), label, field,
			formatProfileNumber(validated));
		pendingActions.put(userId, pending);
		return confirmationResponse("확인할게요. " + label + "를 "
			+ formatProfileNumber(validated) + profileUnit(field) + "(으)로 변경할까요?");
	}

	private ChatResponse prepareActivityLevelUpdate(Long userId, String profileValue, String rawMessage) {
		String activityLevel = resolveActivityLevel(profileValue, rawMessage);
		if (activityLevel == null) {
			PendingAction pending = PendingAction.forProfileChoice("update_activity_level", "활동량", "activityLevel",
				"activity_level");
			pendingActions.put(userId, pending);
			return responseWithOptions("변경할 활동량을 골라 주세요.", activityLevelOptions());
		}

		PendingAction pending = PendingAction.forProfileConfirmation("update_activity_level", "활동량", "activityLevel",
			activityLevel);
		pendingActions.put(userId, pending);
		return confirmationResponse("확인할게요. 활동량을 " + activityLevelLabel(activityLevel) + "(으)로 변경할까요?");
	}

	private ChatResponse prepareHealthGoalUpdate(Long userId, String profileValue, String rawMessage) {
		String healthGoal = resolveHealthGoal(profileValue, rawMessage);
		if (healthGoal == null) {
			PendingAction pending = PendingAction.forProfileChoice("update_health_goal", "건강 목표", "healthGoal",
				"health_goal");
			pendingActions.put(userId, pending);
			return responseWithOptions("변경할 건강 목표를 골라 주세요.", healthGoalOptions());
		}

		PendingAction pending = PendingAction.forProfileConfirmation("update_health_goal", "건강 목표", "healthGoal",
			healthGoal);
		pendingActions.put(userId, pending);
		return confirmationResponse("확인할게요. 건강 목표를 " + healthGoalLabel(healthGoal) + "(으)로 변경할까요?");
	}

	private ChatResponse prepareAllergyUpdate(Long userId, String profileValue) {
		String allergy = trimToNull(profileValue);
		if (allergy == null || looksLikeBareAllergyCommand(allergy)) {
			PendingAction pending = PendingAction.forProfileValueInput("update_allergy", "알레르기", "allergy");
			pendingActions.put(userId, pending);
			return new ChatResponse("변경할 알레르기 내용을 알려 주세요.");
		}

		PendingAction pending = PendingAction.forProfileConfirmation("update_allergy", "알레르기", "allergy", allergy);
		pendingActions.put(userId, pending);
		return confirmationResponse("확인할게요. 알레르기 정보를 '" + allergy + "'(으)로 변경할까요?");
	}

	private List<FoodSummaryResponse> searchFoods(String keyword) {
		return foodService.search(keyword, 1, 10).items();
	}

	private List<MedicationSnapshot> searchMedications(String keyword) {
		LinkedHashMap<String, MedicationSnapshot> merged = new LinkedHashMap<>();
		for (String searchKeyword : medicationSearchKeywords(keyword)) {
			for (MedicationSnapshot snapshot : medicationService.searchByItemName(searchKeyword, 1, 10).items()) {
				String key = snapshot.getItemSeq() == null ? snapshot.getItemName() : snapshot.getItemSeq();
				merged.putIfAbsent(key, snapshot);
			}
		}
		return new ArrayList<>(merged.values());
	}

	private List<String> medicationSearchKeywords(String keyword) {
		String source = trimToNull(keyword);
		if (source == null) {
			return List.of();
		}

		LinkedHashMap<String, String> keywords = new LinkedHashMap<>();
		addMedicationKeyword(keywords, source);
		addMedicationKeyword(keywords, source.replace(" ", ""));

		String alias = MEDICATION_ALIASES.get(source.toLowerCase(Locale.ROOT).replace(" ", ""));
		if (alias != null) {
			addMedicationKeyword(keywords, alias);
			addMedicationKeyword(keywords, alias.replace(" ", ""));
		}

		Matcher matcher = MEDICATION_TOKEN_PATTERN.matcher(source);
		while (matcher.find()) {
			String token = trimToNull(matcher.group());
			if (token == null) {
				continue;
			}
			addMedicationKeyword(keywords, token);
			String mapped = MEDICATION_ALIASES.get(token.toLowerCase(Locale.ROOT));
			if (mapped != null) {
				addMedicationKeyword(keywords, mapped);
			}
		}
		return new ArrayList<>(keywords.values());
	}

	private void addMedicationKeyword(Map<String, String> keywords, String keyword) {
		String normalized = trimToNull(keyword);
		if (normalized == null) {
			return;
		}
		keywords.putIfAbsent(normalized.toLowerCase(Locale.ROOT), normalized);
	}

	private List<EntryCandidate> findFoodEntries(DietResponse diet, String foodName, String rawMessage) {
		List<EntryCandidate> result = new ArrayList<>();
		for (DietJsonEntry entry : diet.consumedFoods()) {
			Map<String, Object> data = entry.data();
			if (data == null) {
				continue;
			}
			String name = valueAsString(data.get("name"));
			String entryId = valueAsString(data.get("entryId"));
			if (name == null || entryId == null) {
				continue;
			}
			if (foodName != null && !name.contains(foodName)) {
				continue;
			}
			if (foodName == null && !containsRelevantToken(rawMessage, name, entry.time())) {
				continue;
			}
			result.add(new EntryCandidate(entryId, name, entry.time()));
		}
		return result;
	}

	private List<EntryCandidate> findMedicationEntries(DietResponse diet, String medicationName, String rawMessage) {
		List<EntryCandidate> result = new ArrayList<>();
		for (DietJsonEntry entry : diet.currentMedications()) {
			Map<String, Object> data = entry.data();
			if (data == null) {
				continue;
			}
			String name = valueAsString(data.get("itemName"));
			String entryId = valueAsString(data.get("entryId"));
			if (name == null || entryId == null) {
				continue;
			}
			if (medicationName != null && !name.contains(medicationName)) {
				continue;
			}
			if (medicationName == null && !containsRelevantToken(rawMessage, name, entry.time())) {
				continue;
			}
			result.add(new EntryCandidate(entryId, name, entry.time()));
		}
		return result;
	}

	private boolean containsRelevantToken(String rawMessage, String name, String time) {
		if (rawMessage == null || rawMessage.isBlank()) {
			return true;
		}
		if (rawMessage.contains(name)) {
			return true;
		}
		String mealType = resolveMealType(null, rawMessage);
		return mealType != null && mealType.equals(time);
	}

	private List<CandidateOption> toFoodCandidates(List<FoodSummaryResponse> candidates) {
		List<CandidateOption> result = new ArrayList<>();
		for (FoodSummaryResponse candidate : candidates) {
			result.add(new CandidateOption(String.valueOf(candidate.foodId()), candidate.name(),
				candidate.category() == null ? "" : candidate.category()));
		}
		return result;
	}

	private List<CandidateOption> toMedicationCandidates(List<MedicationSnapshot> candidates) {
		List<CandidateOption> result = new ArrayList<>();
		for (MedicationSnapshot candidate : candidates) {
			result.add(new CandidateOption(candidate.getItemSeq(), candidate.getItemName(),
				candidate.getEntpName() == null ? "" : candidate.getEntpName()));
		}
		return result;
	}

	private List<CandidateOption> toEntryCandidates(List<EntryCandidate> candidates) {
		List<CandidateOption> result = new ArrayList<>();
		for (EntryCandidate candidate : candidates) {
			result.add(new CandidateOption(candidate.entryId(),
				candidate.name() + " (" + displayExtra(candidate.mealType()) + ")",
				candidate.mealType()));
		}
		return result;
	}

	private List<ChatOption> toChatOptions(List<CandidateOption> candidates) {
		return candidates.stream()
			.map(candidate -> new ChatOption(candidate.label(), candidate.id()))
			.toList();
	}

	private List<ChatOption> mealTypeOptions() {
		return List.of(
			new ChatOption("아침", "BREAKFAST"),
			new ChatOption("점심", "LUNCH"),
			new ChatOption("저녁", "DINNER"),
			new ChatOption("간식", "SNACK")
		);
	}

	private List<ChatOption> confirmationOptions() {
		return List.of(
			new ChatOption("확인", "confirm"),
			new ChatOption("취소", "cancel")
		);
	}

	private List<ChatOption> activityLevelOptions() {
		return List.of(
			new ChatOption("낮음", "LOW"),
			new ChatOption("보통", "NORMAL"),
			new ChatOption("높음", "HIGH"),
			new ChatOption("매우 높음", "VERY_HIGH")
		);
	}

	private List<ChatOption> healthGoalOptions() {
		return List.of(
			new ChatOption("체중 감량", "DIET"),
			new ChatOption("체중 유지", "MAINTAIN"),
			new ChatOption("근육 증가", "MUSCLE")
		);
	}

	private CandidateOption selectCandidate(List<CandidateOption> candidates, String message) {
		String trimmed = requireMessage(message);
		for (int i = 0; i < candidates.size(); i += 1) {
			if (trimmed.equals(String.valueOf(i + 1))) {
				return candidates.get(i);
			}
		}
		for (CandidateOption candidate : candidates) {
			if (trimmed.equals(candidate.id())) {
				return candidate;
			}
			if (trimmed.equals(candidate.label()) || trimmed.contains(candidate.label())) {
				return candidate;
			}
			if (!candidate.extra().isBlank()) {
				if (trimmed.equals(candidate.extra()) || trimmed.contains(candidate.extra())) {
					return candidate;
				}
				if (isMealToken(trimmed, candidate.extra())) {
					return candidate;
				}
			}
		}
		return null;
	}

	private boolean isMealToken(String message, String extra) {
		String mealType = resolveMealType(null, message);
		return mealType != null && mealType.equals(extra);
	}

	private String displayExtra(String extra) {
		return switch (extra) {
			case "BREAKFAST", "LUNCH", "DINNER", "SNACK" -> mealTypeLabel(extra);
			default -> extra;
		};
	}

	private ChatResponse responseWithOptions(String answer, List<ChatOption> options) {
		return new ChatResponse(answer, options);
	}

	private ChatResponse confirmationResponse(String answer) {
		return responseWithOptions(answer, confirmationOptions());
	}

	private void requireRequest(ChatRequest request) {
		if (request == null) {
			throw new IllegalArgumentException("chat request is required.");
		}
		if (request.userId() == null || request.userId() <= 0) {
			throw new IllegalArgumentException("userId is required.");
		}
	}

	private String requireMessage(String message) {
		if (message == null || message.isBlank()) {
			throw new IllegalArgumentException("message is required.");
		}
		return message.trim();
	}

	private void requireApiKey() {
		if (apiKey == null || apiKey.isBlank()) {
			throw new IllegalArgumentException("챗봇 API 키가 설정되지 않았습니다.");
		}
	}

	private ChatClient.Builder requireChatClient() {
		ChatClient.Builder builder = chatClientBuilderProvider.getIfAvailable();
		if (builder == null) {
			throw new IllegalArgumentException("챗봇 클라이언트가 설정되지 않았습니다.");
		}
		return builder;
	}

	private String buildReadOnlyPrompt(LocalDate date, String context, String message) {
		return """
			[사용자 MediMeal 컨텍스트]
			기준 날짜: %s
			%s

			[사용자 질문]
			%s
			""".formatted(date, context, message);
	}

	private String buildIntentPrompt(LocalDate date, String message) {
		return """
			기준 날짜: %s
			사용자 입력: %s
			""".formatted(date, message);
	}

	private LocalDate parseDateOrDefault(String value, LocalDate defaultDate) {
		if (value == null || value.isBlank()) {
			return defaultDate;
		}
		try {
			return LocalDate.parse(value.trim());
		} catch (DateTimeParseException exception) {
			return defaultDate;
		}
	}

	private String textValue(JsonNode node, String field, String defaultValue) {
		String value = nullableText(node, field);
		return value == null ? defaultValue : value;
	}

	private String nullableText(JsonNode node, String field) {
		JsonNode valueNode = node.path(field);
		if (valueNode.isMissingNode() || valueNode.isNull()) {
			return null;
		}
		return trimToNull(valueNode.asText(null));
	}

	private Double numberValue(JsonNode node, String field) {
		JsonNode valueNode = node.path(field);
		if (!valueNode.isNumber()) {
			return null;
		}
		return valueNode.doubleValue();
	}

	private Double defaultQuantity(Double quantity) {
		return quantity == null || quantity <= 0 ? 1.0 : quantity;
	}

	private String resolveMealType(String fromIntent, String message) {
		String direct = normalizeMealTypeToken(fromIntent);
		if (direct != null) {
			return direct;
		}
		String fromMessage = normalizeMealTypeToken(message);
		if (fromMessage != null) {
			return fromMessage;
		}
		if (fromIntent != null && !fromIntent.isBlank()) {
			return fromIntent;
		}
		String normalized = message.toLowerCase(Locale.ROOT);
		if (normalized.contains("아침") || normalized.contains("조식")) {
			return "BREAKFAST";
		}
		if (normalized.contains("점심") || normalized.contains("중식")) {
			return "LUNCH";
		}
		if (normalized.contains("저녁") || normalized.contains("석식")) {
			return "DINNER";
		}
		if (normalized.contains("간식") || normalized.contains("야식")) {
			return "SNACK";
		}
		return null;
	}

	private String normalizeMealTypeToken(String value) {
		String token = trimToNull(value);
		if (token == null) {
			return null;
		}

		String upper = token.toUpperCase(Locale.ROOT);
		if (List.of("BREAKFAST", "LUNCH", "DINNER", "SNACK").contains(upper)) {
			return upper;
		}

		String normalized = token.replace(" ", "").toLowerCase(Locale.ROOT);
		if (normalized.contains("아침") || normalized.contains("조식")) {
			return "BREAKFAST";
		}
		if (normalized.contains("점심") || normalized.contains("중식")) {
			return "LUNCH";
		}
		if (normalized.contains("저녁") || normalized.contains("석식")) {
			return "DINNER";
		}
		if (normalized.contains("간식") || normalized.contains("야식")) {
			return "SNACK";
		}
		return null;
	}

	private String resolveActivityLevel(String fromIntent, String message) {
		String source = trimToNull(fromIntent);
		if (source != null) {
			String normalized = source.toUpperCase(Locale.ROOT);
			if (List.of("LOW", "NORMAL", "HIGH", "VERY_HIGH").contains(normalized)) {
				return normalized;
			}
		}
		if (message == null || message.isBlank()) {
			return null;
		}
		String normalized = message.replace(" ", "").toLowerCase(Locale.ROOT);
		if (normalized.contains("매우높음") || normalized.contains("아주높음")) {
			return "VERY_HIGH";
		}
		if (normalized.contains("높음")) {
			return "HIGH";
		}
		if (normalized.contains("보통") || normalized.contains("중간") || normalized.contains("일반")) {
			return "NORMAL";
		}
		if (normalized.contains("낮음") || normalized.contains("적음")) {
			return "LOW";
		}
		return null;
	}

	private String resolveHealthGoal(String fromIntent, String message) {
		String source = trimToNull(fromIntent);
		if (source != null) {
			String normalized = source.toUpperCase(Locale.ROOT);
			if (List.of("DIET", "MAINTAIN", "MUSCLE").contains(normalized)) {
				return normalized;
			}
		}
		if (message == null || message.isBlank()) {
			return null;
		}
		String normalized = message.replace(" ", "").toLowerCase(Locale.ROOT);
		if (normalized.contains("감량") || normalized.contains("다이어트")) {
			return "DIET";
		}
		if (normalized.contains("증량") || normalized.contains("근육") || normalized.contains("벌크")) {
			return "MUSCLE";
		}
		if (normalized.contains("유지")) {
			return "MAINTAIN";
		}
		return null;
	}

	private boolean isPositive(String message) {
		String normalized = requireMessage(message).replace(" ", "");
		return List.of("네", "예", "응", "맞아", "좋아", "그래", "확인", "맞습니다", "confirm").contains(normalized);
	}

	private boolean isNegative(String message) {
		String normalized = requireMessage(message).replace(" ", "");
		return List.of("아니", "아니오", "취소", "하지마", "하지마요", "취소해", "cancel").contains(normalized);
	}

	private String mealTypeLabel(String mealType) {
		return switch (mealType) {
			case "BREAKFAST" -> "아침";
			case "LUNCH" -> "점심";
			case "DINNER" -> "저녁";
			case "SNACK" -> "간식";
			default -> "기록";
		};
	}

	private String activityLevelLabel(String activityLevel) {
		return switch (activityLevel) {
			case "LOW" -> "낮음";
			case "NORMAL" -> "보통";
			case "HIGH" -> "높음";
			case "VERY_HIGH" -> "매우 높음";
			default -> activityLevel;
		};
	}

	private String healthGoalLabel(String healthGoal) {
		return switch (healthGoal) {
			case "DIET" -> "체중 감량";
			case "MAINTAIN" -> "체중 유지";
			case "MUSCLE" -> "근육 증가";
			default -> healthGoal;
		};
	}

	private String timeLabel(String time) {
		if (time == null || time.isBlank()) {
			return "기록";
		}
		return switch (time) {
			case "BREAKFAST", "LUNCH", "DINNER", "SNACK" -> mealTypeLabel(time);
			case "daily" -> "자동 동기화";
			default -> time;
		};
	}

	private String formatDate(LocalDate date) {
		return date.toString();
	}

	private String formatQuantity(Double quantity) {
		if (quantity == null) {
			return "1회";
		}
		if (Math.abs(quantity - Math.rint(quantity)) < 0.00001d) {
			return (long) Math.rint(quantity) + "개";
		}
		return quantity + "개";
	}

	private Double extractNumericValue(String message) {
		if (message == null || message.isBlank()) {
			return null;
		}
		Matcher matcher = Pattern.compile("(\\d+(?:\\.\\d+)?)").matcher(message);
		if (!matcher.find()) {
			return null;
		}
		try {
			return Double.valueOf(matcher.group(1));
		} catch (NumberFormatException exception) {
			return null;
		}
	}

	private Double validateProfileNumber(String field, Double value) {
		if (value == null) {
			return null;
		}
		return switch (field) {
			case "height" -> value >= 50d && value <= 250d ? value : null;
			case "weight" -> value >= 20d && value <= 300d ? value : null;
			default -> null;
		};
	}

	private String profileNumericGuide(String field) {
		return switch (field) {
			case "height" -> "키를 숫자로 알려 주세요. 예: 170";
			case "weight" -> "몸무게를 숫자로 알려 주세요. 예: 65";
			default -> "변경할 값을 알려 주세요.";
		};
	}

	private String profileUnit(String field) {
		return switch (field) {
			case "height" -> "cm";
			case "weight" -> "kg";
			default -> "";
		};
	}

	private String formatProfileNumber(Double value) {
		if (Math.abs(value - Math.rint(value)) < 0.00001d) {
			return String.valueOf((long) Math.rint(value));
		}
		return String.valueOf(value);
	}

	private boolean looksLikeBareAllergyCommand(String message) {
		String normalized = message.replace(" ", "");
		return List.of("알레르기", "알러지", "알레르기변경", "알레르기수정", "알레르기추가").contains(normalized);
	}

	private String actionForField(String field) {
		return switch (field) {
			case "height" -> "update_height";
			case "weight" -> "update_weight";
			default -> "unknown";
		};
	}

	private UpdateProfileRequest buildProfileUpdateRequest(Long userId, UserProfileResponse profile) {
		UpdateProfileRequest request = new UpdateProfileRequest();
		request.setUserId(userId);
		request.setName(profile.getName());
		request.setNickname(profile.getNickname());
		request.setPhone(profile.getPhone());
		request.setBirthDate(profile.getBirthDate());
		request.setGender(profile.getGender());
		request.setHeight(profile.getHeight());
		request.setWeight(profile.getWeight());
		request.setTargetWeight(profile.getTargetWeight());
		request.setActivityLevel(profile.getActivityLevel());
		request.setHealthGoal(profile.getHealthGoal());
		request.setAllergy(profile.getAllergy());
		request.setContactEmail(profile.getContactEmail());
		return request;
	}

	private String buildProfileUpdatedMessage(PendingAction pendingAction) {
		return switch (pendingAction.action()) {
			case "update_height" -> "키를 " + pendingAction.profileValue()
				+ "cm로 변경했어요. 필요하면 영양 목표도 다시 확인해 보세요.";
			case "update_weight" -> "몸무게를 " + pendingAction.profileValue()
				+ "kg로 변경했어요. 필요하면 영양 목표도 다시 확인해 보세요.";
			case "update_activity_level" -> "활동량을 " + activityLevelLabel(pendingAction.profileValue())
				+ "(으)로 변경했어요. 필요하면 영양 목표도 다시 확인해 보세요.";
			case "update_health_goal" -> "건강 목표를 " + healthGoalLabel(pendingAction.profileValue())
				+ "(으)로 변경했어요. 필요하면 영양 목표도 다시 확인해 보세요.";
			case "update_allergy" -> "알레르기 정보를 '" + pendingAction.profileValue() + "'(으)로 변경했어요.";
			case "clear_allergy" -> "알레르기 정보를 비웠어요.";
			default -> "프로필을 변경했어요.";
		};
	}

	private String buildMedicationSuffix(PendingAction pendingAction) {
		StringBuilder builder = new StringBuilder();
		if (pendingAction.time() != null && !pendingAction.time().isBlank()) {
			builder.append(" (").append(pendingAction.time()).append(")");
		}
		if (pendingAction.dosage() != null && !pendingAction.dosage().isBlank()) {
			builder.append(" ").append(pendingAction.dosage());
		}
		return builder.toString();
	}

	private String normalizeIntentFoodName(String fromIntent, String rawMessage) {
		String source = trimToNull(fromIntent);
		if (source == null) {
			return extractFoodNameCandidate(rawMessage);
		}

		String cleaned = extractFoodNameCandidate(source);
		if (cleaned != null) {
			return cleaned;
		}
		return source;
	}

	private String extractFoodNameCandidate(String message) {
		String cleaned = cleanupEntityCandidate(message);
		if (cleaned == null) {
			return null;
		}

		cleaned = cleaned
			.replaceAll("(\uBA39|\uB9C8\uC2DC|\uAE30\uB85D|\uB4F1\uB85D|\uCD94\uAC00|\uC0AD\uC81C|\uC81C\uAC70|\uC120\uD0DD)([\uAC00-\uD7A3]*)", " ")
			.replaceAll("(\uC624\uB298|\uC5B4\uC81C|\uBC29\uAE08|\uC9C0\uAE08|\uC544\uAE4C|\uC870\uAE08\uC804\uC5D0|\uC870\uAE08\uC804)", " ")
			.replaceAll("(\uC544\uCE68|\uC810\uC2EC|\uC800\uB141|\uAC04\uC2DD|\uC870\uC2DD|\uC911\uC2DD|\uC11D\uC2DD|\uC57C\uC2DD)(\uC5D0|\uC73C\uB85C|\uC740|\uB294)?", " ")
			.replaceAll("(\\uD55C|\\uB450|\\uC138|\\uB124)\\s*(\\uC778\\uBD84|\\uAC1C)", " ")
			.replaceAll("\\d+(?:\\.\\d+)?\\s*(\\uC778\\uBD84|\\uAC1C|g|\\uADF8\\uB7A8)", " ")
			.replaceAll("\\s+", " ")
			.trim();
		return cleaned.isBlank() ? null : cleaned;
	}

	private String normalizeIntentMedicationName(String fromIntent, String rawMessage) {
		String source = trimToNull(fromIntent);
		if (source == null) {
			return extractMedicationNameCandidate(rawMessage);
		}

		String cleaned = extractMedicationNameCandidate(source);
		if (cleaned != null) {
			source = cleaned;
		}
		String alias = MEDICATION_ALIASES.get(source.toLowerCase(Locale.ROOT).replace(" ", ""));
		if (alias != null) {
			return alias;
		}
		if (isAsciiLike(source)) {
			String koreanToken = extractMeaningfulKoreanToken(rawMessage);
			if (koreanToken != null) {
				return koreanToken;
			}
		}
		return source;
	}

	private String extractMedicationNameCandidate(String message) {
		String cleaned = cleanupEntityCandidate(message);
		if (cleaned == null) {
			return null;
		}

		cleaned = cleaned
			.replaceAll("(\uBA39|\uB9C8\uC2DC|\uBCF5\uC6A9|\uAE30\uB85D|\uB4F1\uB85D|\uCD94\uAC00|\uC0AD\uC81C|\uC81C\uAC70|\uC120\uD0DD)([\uAC00-\uD7A3]*)", " ")
			.replaceAll("(\uC624\uB298|\uC5B4\uC81C|\uBC29\uAE08|\uC9C0\uAE08|\uC544\uAE4C|\uC870\uAE08\uC804\uC5D0|\uC870\uAE08\uC804)", " ")
			.replaceAll("(\uC544\uCE68|\uC810\uC2EC|\uC800\uB141|\uAC04\uC2DD|\uC870\uC2DD|\uC911\uC2DD|\uC11D\uC2DD|\uC57C\uC2DD)(\uC5D0|\uC73C\uB85C|\uC740|\uB294)?", " ")
			.replaceAll("(\\uD55C|\\uB450|\\uC138|\\uB124)\\s*(\\uC54C|\\uC815|\\uCEA1\\uC290|\\uD3EC)", " ")
			.replaceAll("\\d+(?:\\.\\d+)?\\s*(\\uC54C|\\uC815|\\uCEA1\\uC290|\\uD3EC|mg|ml)", " ")
			.replaceAll("\\s+", " ")
			.trim();
		return cleaned.isBlank() ? null : cleaned;
	}

	private String cleanupEntityCandidate(String message) {
		String source = trimToNull(message);
		if (source == null) {
			return null;
		}
		return source
			.replaceAll("[,.!?]", " ")
			.replaceAll("(\uAE30\uB85D\uD558\uAE30|\uAE30\uB85D\uD574\uC918|\uB4F1\uB85D\uD574\uC918|\uCD94\uAC00\uD574\uC918|\uC0AD\uC81C\uD574\uC918|\uC9C0\uC6CC\uC918)", " ")
			.replaceAll("\\s+", " ")
			.trim();
	}

	private boolean isAsciiLike(String value) {
		return value != null && value.matches("[A-Za-z0-9 _\\-]+");
	}

	private String extractMeaningfulKoreanToken(String message) {
		if (message == null || message.isBlank()) {
			return null;
		}
		Matcher matcher = HANGUL_TOKEN_PATTERN.matcher(message);
		while (matcher.find()) {
			String token = matcher.group();
			if (isIgnorableKoreanToken(token)) {
				continue;
			}
			return token;
		}
		return null;
	}

	private boolean isIgnorableKoreanToken(String token) {
		return List.of("\uC624\uB298", "\uC5B4\uC81C", "\uBC29\uAE08", "\uC9C0\uAE08", "\uC544\uAE4C", "\uC870\uAE08", "\uC815\uB3C4",
			"\uD55C\uC54C", "\uB450\uC54C", "\uC138\uC54C", "\uC544\uCE68", "\uC810\uC2EC", "\uC800\uB141", "\uAC04\uC2DD",
			"\uBA39\uC5C8\uC5B4", "\uBA39\uC5C8\uB294\uB370", "\uBCF5\uC6A9", "\uAE30\uB85D", "\uCD94\uAC00", "\uC0AD\uC81C",
			"\uD574\uC918", "\uB9D0\uC774\uC57C", "\uC9C4\uD1B5\uC81C").contains(token);
	}

	private boolean looksLikeMedicationMessage(String message) {
		String normalized = message == null ? "" : message.replace(" ", "").toLowerCase(Locale.ROOT);
		if (normalized.isBlank()) {
			return false;
		}
		if (normalized.contains("\uC57D") || normalized.contains("\uBCF5\uC6A9") || normalized.contains("\uCEA1\uC290")
			|| normalized.contains("\uC815") || normalized.contains("\uC54C") || normalized.contains("mg")) {
			return true;
		}
		for (String alias : MEDICATION_ALIASES.keySet()) {
			if (normalized.contains(alias)) {
				return true;
			}
		}
		for (String alias : MEDICATION_ALIASES.values()) {
			if (normalized.contains(alias)) {
				return true;
			}
		}
		return false;
	}

	// 메시지에서 무게(g)를 추출한다. kg/킬로는 g으로 환산하며, 없으면 null.
	private Double extractGrams(String message) {
		if (message == null || message.isBlank()) {
			return null;
		}
		Matcher matcher = GRAM_PATTERN.matcher(message);
		if (!matcher.find()) {
			return null;
		}
		double value;
		try {
			value = Double.parseDouble(matcher.group(1));
		} catch (NumberFormatException e) {
			return null;
		}
		String unit = matcher.group(2).toLowerCase(Locale.ROOT);
		if (unit.startsWith("k") || unit.startsWith("킬")) {
			value *= 1000.0;
		}
		return value > 0 ? value : null;
	}

	// 확인/완료 메시지용 분량 표기. 무게(g) 입력이면 g으로, 아니면 개수로 표기한다.
	private String formatFoodAmount(PendingAction pendingAction) {
		Double grams = pendingAction.grams();
		if (grams == null) {
			return formatQuantity(pendingAction.quantity());
		}
		if (Math.abs(grams - Math.rint(grams)) < 0.00001d) {
			return (long) Math.rint(grams) + "g";
		}
		return grams + "g";
	}

	private Double extractPortionQuantity(String message) {
		if (message == null || message.isBlank()) {
			return null;
		}
		if (message.contains("\uD55C\uC785") || message.contains("1\uC778\uBD84") || message.contains("\uD55C \uC778\uBD84")) {
			return 1.0;
		}
		if (message.contains("\uB450\uC785") || message.contains("2\uC778\uBD84") || message.contains("\uB450 \uC778\uBD84")) {
			return 2.0;
		}
		if (message.contains("\uC138\uC785") || message.contains("3\uC778\uBD84") || message.contains("\uC138 \uC778\uBD84")) {
			return 3.0;
		}
		return null;
	}

	private String trimToNull(String value) {
		if (value == null) {
			return null;
		}
		String trimmed = value.trim();
		return trimmed.isEmpty() ? null : trimmed;
	}

	private String valueAsString(Object value) {
		return value == null ? null : trimToNull(value.toString());
	}

	private record IntentAnalysis(
		String mode,
		String action,
		String date,
		String foodName,
		String medicationName,
		String mealType,
		Double quantity,
		String time,
		String dosage,
		String profileValue,
		Double profileNumber,
		String entryHint,
		boolean multiple,
		String rawMessage
	) {
	}

	private record EntryCandidate(
		String entryId,
		String name,
		String mealType
	) {
	}

	private record CandidateOption(
		String id,
		String label,
		String extra
	) {
	}

	private enum PendingStage {
		CLARIFICATION,
		CONFIRMATION
	}

	private record PendingAction(
		PendingStage stage,
		String clarificationType,
		String action,
		LocalDate date,
		String targetName,
		Long foodId,
		String mealType,
		Double quantity,
		Double grams,
		String time,
		String dosage,
		String entryId,
		String itemSeq,
		String profileField,
		String profileValue,
		List<CandidateOption> candidates,
		Instant expiresAt
	) {

		private static PendingAction forFoodChoice(String action, LocalDate date, String targetName, String mealType,
			Double quantity, Double grams, List<CandidateOption> candidates) {
			return new PendingAction(PendingStage.CLARIFICATION, "food_choice", action, date, targetName, null,
				mealType, quantity, grams, null, null, null, null, null, null, candidates, nextExpiry());
		}

		private static PendingAction forMedicationChoice(String action, LocalDate date, String targetName, String time,
			String dosage, List<CandidateOption> candidates) {
			return new PendingAction(PendingStage.CLARIFICATION, "medication_choice", action, date, targetName, null,
				null, null, null, time, dosage, null, null, null, null, candidates, nextExpiry());
		}

		private static PendingAction forMealChoice(String action, LocalDate date, String targetName, Long foodId,
			Double quantity, Double grams) {
			return new PendingAction(PendingStage.CLARIFICATION, "meal", action, date, targetName, foodId,
				null, quantity, grams, null, null, null, null, null, null, List.of(), nextExpiry());
		}

		private static PendingAction forEntryChoice(String action, LocalDate date, String targetName,
			List<CandidateOption> candidates) {
			return new PendingAction(PendingStage.CLARIFICATION, "entry_choice", action, date, targetName, null,
				null, null, null, null, null, null, null, null, null, candidates, nextExpiry());
		}

		private static PendingAction forNameRetry(String action, LocalDate date, String targetName, String mealType,
			Double quantity, String time, String dosage) {
			return new PendingAction(PendingStage.CLARIFICATION, "name_retry", action, date, targetName, null,
				mealType, quantity, null, time, dosage, null, null, null, null, List.of(), nextExpiry());
		}

		private static PendingAction forIntentBridge(String action, LocalDate date) {
			return new PendingAction(PendingStage.CLARIFICATION, "intent_bridge", action, date, null, null,
				null, null, null, null, null, null, null, null, null, List.of(), nextExpiry());
		}

		private static PendingAction forConfirmation(String action, LocalDate date, String targetName, Long foodId,
			String mealType, Double quantity, Double grams, String time, String dosage, String entryId, String itemSeq) {
			return new PendingAction(PendingStage.CONFIRMATION, null, action, date, targetName, foodId, mealType,
				quantity, grams, time, dosage, entryId, itemSeq, null, null, List.of(), nextExpiry());
		}

		private static PendingAction forProfileChoice(String action, String targetName, String profileField,
			String clarificationType) {
			return new PendingAction(PendingStage.CLARIFICATION, clarificationType, action, null, targetName, null,
				null, null, null, null, null, null, null, profileField, null, List.of(), nextExpiry());
		}

		private static PendingAction forProfileValueInput(String action, String targetName, String profileField) {
			return new PendingAction(PendingStage.CLARIFICATION, "profile_value", action, null, targetName, null,
				null, null, null, null, null, null, null, profileField, null, List.of(), nextExpiry());
		}

		private static PendingAction forProfileConfirmation(String action, String targetName, String profileField,
			String profileValue) {
			return new PendingAction(PendingStage.CONFIRMATION, null, action, null, targetName, null, null, null,
				null, null, null, null, null, profileField, profileValue, List.of(), nextExpiry());
		}

		private static Instant nextExpiry() {
			return Instant.now().plusSeconds(PENDING_TTL_SECONDS);
		}

		private PendingAction withMealType(String nextMealType) {
			return new PendingAction(stage, clarificationType, action, date, targetName, foodId, nextMealType,
				quantity, grams, time, dosage, entryId, itemSeq, profileField, profileValue, candidates, nextExpiry());
		}

		private PendingAction withFoodSelection(String nextFoodId, String nextTargetName) {
			return new PendingAction(stage, clarificationType, action, date, nextTargetName, Long.valueOf(nextFoodId),
				mealType, quantity, grams, time, dosage, entryId, itemSeq, profileField, profileValue, candidates, nextExpiry());
		}

		private PendingAction withMedicationSelection(String nextItemSeq, String nextTargetName) {
			return new PendingAction(stage, clarificationType, action, date, nextTargetName, foodId, mealType,
				quantity, grams, time, dosage, entryId, nextItemSeq, profileField, profileValue, candidates, nextExpiry());
		}

		private PendingAction withEntrySelection(String nextEntryId, String nextTargetName, String nextMealType) {
			return new PendingAction(stage, clarificationType, action, date, nextTargetName, foodId, nextMealType,
				quantity, grams, time, dosage, nextEntryId, itemSeq, profileField, profileValue, candidates, nextExpiry());
		}

		private PendingAction withStage(PendingStage nextStage) {
			return new PendingAction(nextStage, clarificationType, action, date, targetName, foodId, mealType,
				quantity, grams, time, dosage, entryId, itemSeq, profileField, profileValue, candidates, nextExpiry());
		}

		private PendingAction withClarificationType(String nextClarificationType) {
			return new PendingAction(stage, nextClarificationType, action, date, targetName, foodId, mealType,
				quantity, grams, time, dosage, entryId, itemSeq, profileField, profileValue, candidates, nextExpiry());
		}

		private PendingAction withCandidates(List<CandidateOption> nextCandidates) {
			return new PendingAction(stage, clarificationType, action, date, targetName, foodId, mealType,
				quantity, grams, time, dosage, entryId, itemSeq, profileField, profileValue, nextCandidates, nextExpiry());
		}

		private PendingAction withProfileValue(String nextProfileValue) {
			return new PendingAction(stage, clarificationType, action, date, targetName, foodId, mealType,
				quantity, grams, time, dosage, entryId, itemSeq, profileField, nextProfileValue, candidates, nextExpiry());
		}

		private PendingAction refreshExpiry() {
			return new PendingAction(stage, clarificationType, action, date, targetName, foodId, mealType,
				quantity, grams, time, dosage, entryId, itemSeq, profileField, profileValue, candidates, nextExpiry());
		}

		private boolean isExpired() {
			return expiresAt.isBefore(Instant.now());
		}
	}
}
