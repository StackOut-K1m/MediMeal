package com.medimeal.backend.domain.notification.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.medimeal.backend.domain.food.dto.ScheduledFoodItem;
import com.medimeal.backend.domain.food.service.FoodService;
import com.medimeal.backend.domain.medication.dto.ScheduledMedicationItem;
import com.medimeal.backend.domain.medication.service.MedicationService;
import com.medimeal.backend.domain.notification.dao.NotificationDao;
import com.medimeal.backend.domain.notification.dto.NotificationResponse;
import com.medimeal.backend.domain.notification.dto.NotificationSettingsRequest;
import com.medimeal.backend.domain.notification.dto.NotificationSettingsResponse;
import com.medimeal.backend.domain.notification.dto.NotificationSettingsRow;

@Service
public class NotificationService {

	private static final ZoneId ZONE_ID = ZoneId.of("Asia/Seoul");
	private static final int LIST_LIMIT = 50;
	private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");
	private static final Set<Integer> RETENTION_DAYS = Set.of(7, 30, 90);
	private static final Map<String, String> SLOT_LABELS = Map.of("BREAKFAST", "아침", "MORNING", "아침", "LUNCH", "점심",
			"SNACK", "간식", "DINNER", "저녁", "BEDTIME", "취침 전");

	private final NotificationDao notificationDao;
	private final FoodService foodService;
	private final MedicationService medicationService;

	public NotificationService(NotificationDao notificationDao, FoodService foodService,
			MedicationService medicationService) {
		this.notificationDao = notificationDao;
		this.foodService = foodService;
		this.medicationService = medicationService;
	}

	@Transactional
	public NotificationResponse getNotifications(Long userId) {
		requireUserId(userId);
		NotificationSettingsRow settings = getSettingsRow(userId);
		LocalDate today = LocalDate.now(ZONE_ID);
		notificationDao.deleteOlderThan(userId, today.minusDays(settings.retentionDays()));
		createDueReminders(userId, settings, today);
		return new NotificationResponse(notificationDao.findNotifications(userId, LIST_LIMIT),
				notificationDao.countUnread(userId));
	}

	@Transactional
	public void markRead(Long userId, Long notificationId) {
		requireUserId(userId);
		if (notificationId == null || notificationId <= 0) {
			throw new IllegalArgumentException("notificationId is required.");
		}
		notificationDao.markRead(userId, notificationId);
	}

	@Transactional
	public void markAllRead(Long userId) {
		requireUserId(userId);
		notificationDao.markAllRead(userId);
	}

	@Transactional
	public NotificationSettingsResponse getSettings(Long userId) {
		requireUserId(userId);
		return toSettingsResponse(getSettingsRow(userId));
	}

	@Transactional
	public NotificationSettingsResponse updateSettings(Long userId, NotificationSettingsRequest request) {
		requireUserId(userId);
		if (request == null || request.retentionDays() == null || !RETENTION_DAYS.contains(request.retentionDays())) {
			throw new IllegalArgumentException("알림 보관 기간은 7일, 30일, 90일 중에서 선택해 주세요.");
		}
		LocalTime morning = parseTime(request.morningTime(), "아침");
		LocalTime lunch = parseTime(request.lunchTime(), "점심");
		LocalTime snack = parseTime(request.snackTime(), "간식");
		LocalTime dinner = parseTime(request.dinnerTime(), "저녁");
		LocalTime bedtime = parseTime(request.bedtimeTime(), "취침 전");
		notificationDao.ensureSettings(userId);
		notificationDao.updateSettings(userId, morning, lunch, snack, dinner, bedtime, request.retentionDays());
		notificationDao.deleteOlderThan(userId, LocalDate.now(ZONE_ID).minusDays(request.retentionDays()));
		return toSettingsResponse(notificationDao.findSettings(userId));
	}

	@Transactional
	public void deleteRead(Long userId) {
		requireUserId(userId);
		notificationDao.deleteRead(userId);
	}

	@Transactional
	public void createNoticeNotifications(Long postId, String postTitle) {
		if (postId == null || postId <= 0) {
			throw new IllegalArgumentException("postId is required.");
		}
		if (postTitle == null || postTitle.isBlank()) {
			throw new IllegalArgumentException("postTitle is required.");
		}
		notificationDao.insertNoticeForAllUsers(postId, LocalDate.now(ZONE_ID), postTitle.trim(),
				"/community/" + postId);
	}

	@Transactional
	public void createInquiryReplyNotification(Long userId, Long commentId, Long postId, String postTitle) {
		requireUserId(userId);
		if (commentId == null || commentId <= 0) {
			throw new IllegalArgumentException("commentId is required.");
		}
		if (postId == null || postId <= 0) {
			throw new IllegalArgumentException("postId is required.");
		}
		if (postTitle == null || postTitle.isBlank()) {
			throw new IllegalArgumentException("postTitle is required.");
		}
		notificationDao.insertReminder(userId, "INQUIRY", commentId, LocalDate.now(ZONE_ID), "REPLIED", "문의 답변 등록",
				postTitle.trim(), "/community/" + postId);
	}

	private void createDueReminders(Long userId, NotificationSettingsRow settings, LocalDate today) {
		LocalTime now = LocalTime.now(ZONE_ID);

		for (ScheduledFoodItem food : foodService.getScheduledFoods(userId, today)) {
			for (String slot : food.mealTimes()) {
				if (!isDue(slot, now, settings))
					continue;
				notificationDao.insertReminder(userId, "FOOD", food.userFoodId(), today, slot, "식단 리마인더",
						foodMessage(food, slot), "/foods");
			}
		}

		for (ScheduledMedicationItem medication : medicationService.getScheduledMedications(userId, today)) {
			for (String slot : medication.doseTimes()) {
				if (!isDue(slot, now, settings))
					continue;
				notificationDao.insertReminder(userId, "MEDICATION", medication.userMedicationId(), today, slot,
						"복약 리마인더", medicationMessage(medication, slot), "/medications");
			}
		}
	}

	private boolean isDue(String slot, LocalTime now, NotificationSettingsRow settings) {
		LocalTime time = switch (slot) {
		case "BREAKFAST", "MORNING" -> settings.morningTime();
		case "LUNCH" -> settings.lunchTime();
		case "SNACK" -> settings.snackTime();
		case "DINNER" -> settings.dinnerTime();
		case "BEDTIME" -> settings.bedtimeTime();
		default -> null;
		};
		return time != null && !now.isBefore(time);
	}

	private NotificationSettingsRow getSettingsRow(Long userId) {
		notificationDao.ensureSettings(userId);
		NotificationSettingsRow settings = notificationDao.findSettings(userId);
		if (settings == null) {
			throw new IllegalArgumentException("알림 설정을 불러오지 못했습니다.");
		}
		return settings;
	}

	private NotificationSettingsResponse toSettingsResponse(NotificationSettingsRow settings) {
		return new NotificationSettingsResponse(settings.morningTime().format(TIME_FORMAT),
				settings.lunchTime().format(TIME_FORMAT), settings.snackTime().format(TIME_FORMAT),
				settings.dinnerTime().format(TIME_FORMAT), settings.bedtimeTime().format(TIME_FORMAT),
				settings.retentionDays());
	}

	private LocalTime parseTime(String value, String label) {
		try {
			return LocalTime.parse(value, TIME_FORMAT);
		} catch (DateTimeParseException | NullPointerException exception) {
			throw new IllegalArgumentException(label + " 알림 시간을 확인해 주세요.");
		}
	}

	private String foodMessage(ScheduledFoodItem food, String slot) {
		String amount = food.amount() == null ? food.quantity() : formatAmount(food.amount(), food.amountUnit());
		return SLOT_LABELS.getOrDefault(slot, slot) + " 식품: " + food.name()
				+ (amount == null || amount.isBlank() ? "" : " (" + amount + ")");
	}

	private String medicationMessage(ScheduledMedicationItem medication, String slot) {
		String dosage = medication.dosage();
		return SLOT_LABELS.getOrDefault(slot, slot) + " 복약: " + medication.itemName()
				+ (dosage == null || dosage.isBlank() ? "" : " (" + dosage + ")");
	}

	private String formatAmount(Double amount, String unit) {
		String value = BigDecimal.valueOf(amount).stripTrailingZeros().toPlainString();
		return value + ("GRAM".equals(unit) ? "g" : "개");
	}

	private void requireUserId(Long userId) {
		if (userId == null || userId <= 0) {
			throw new IllegalArgumentException("userId is required.");
		}
	}
}
