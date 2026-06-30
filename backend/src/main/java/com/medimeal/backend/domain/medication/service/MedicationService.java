package com.medimeal.backend.domain.medication.service;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.medimeal.backend.domain.medication.dao.MedicationDao;
import com.medimeal.backend.domain.medication.dto.MedicationCalendarDay;
import com.medimeal.backend.domain.medication.dto.MedicationCalendarResponse;
import com.medimeal.backend.domain.medication.dto.MedicationSearchResponse;
import com.medimeal.backend.domain.medication.dto.MedicationSnapshot;
import com.medimeal.backend.domain.medication.dto.ScheduledMedicationItem;
import com.medimeal.backend.domain.medication.dto.UpdateMedicationScheduleRequest;
import com.medimeal.backend.domain.medication.dto.UserMedicationItem;
import com.medimeal.backend.domain.medication.dto.UserMedicationResponse;
import com.medimeal.backend.domain.medication.dto.UserMedicationRow;

@Service
public class MedicationService {

	private static final int DEFAULT_PAGE = 1;
	private static final int DEFAULT_SIZE = 10;
	private static final int MAX_SIZE = 100;
	private static final String SOURCE = "DRB_EASY_DRUG_INFO";
	private static final Set<String> DOSE_TIMES = Set.of("MORNING", "LUNCH", "DINNER", "BEDTIME");

	private final MedicationApiClient medicationApiClient;
	private final MedicationDao medicationDao;
	private final ObjectMapper objectMapper;

	public MedicationService(MedicationApiClient medicationApiClient, MedicationDao medicationDao,
			ObjectMapper objectMapper) {
		this.medicationApiClient = medicationApiClient;
		this.medicationDao = medicationDao;
		this.objectMapper = objectMapper;
	}

	public MedicationSearchResponse searchByItemName(String itemName, int page, int size) {
		String normalizedItemName = requireText(itemName, "itemName");
		int normalizedPage = normalizePage(page);
		int normalizedSize = normalizeSize(size);
		int offset = (normalizedPage - 1) * normalizedSize;
		return new MedicationSearchResponse(medicationDao.searchSnapshots(normalizedItemName, offset, normalizedSize),
				normalizedPage, normalizedSize, medicationDao.countSnapshots(normalizedItemName));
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
		return new UserMedicationResponse(userId,
				medicationDao.findUserMedications(userId).stream().map(this::toUserMedicationItem).toList());
	}

	@Transactional
	public MedicationSnapshot registerUserMedication(Long userId, MedicationSnapshot medication, String dosage,
			String doseTime, String memo, LocalDate startDate, LocalDate endDate, Integer intervalDays,
			List<String> doseTimes, Boolean favorite) {
		requireUserId(userId);
		validateMedication(medication);
		validateSchedule(startDate, endDate, intervalDays, doseTimes, true);
		medication.setSource(SOURCE);

		medicationDao.upsertSnapshot(medication);
		MedicationSnapshot saved = medicationDao.findSnapshotByItemSeq(medication.getItemSeq());
		if (saved == null) {
			throw new IllegalArgumentException("Medication with the same name is already registered.");
		}
		medicationDao.insertUserMedication(userId, saved.getId(), trimToNull(dosage), trimToNull(doseTime),
				trimToNull(memo), startDate, endDate, intervalDays, writeDoseTimes(doseTimes), favorite);
		return saved;
	}

	@Transactional
	public void updateMedicationSchedule(Long userId, Long userMedicationId, UpdateMedicationScheduleRequest request) {
		requireUserId(userId);
		requireUserMedicationId(userMedicationId);
		if (request == null) {
			throw new IllegalArgumentException("schedule request is required.");
		}

		validateSchedule(request.startDate(), request.endDate(), request.intervalDays(), request.doseTimes(), false);
		medicationDao.updateMedicationSchedule(userId, userMedicationId, request.startDate(), request.endDate(),
				request.intervalDays(), writeDoseTimes(request.doseTimes()), trimToNull(request.dosage()),
				trimToNull(request.memo()));
	}

	// 스케줄만 해제하고, 즐겨찾기로도 쓰이지 않는 행이면 완전히 삭제한다(해제 후 부활 방지).
	@Transactional
	public void clearMedicationScheduleAndCleanup(Long userId, Long userMedicationId) {
		clearMedicationSchedule(userId, userMedicationId);
		medicationDao.deleteUserMedicationIfUnused(userId, userMedicationId);
	}

	public void clearMedicationSchedule(Long userId, Long userMedicationId) {
		requireUserId(userId);
		requireUserMedicationId(userMedicationId);
		medicationDao.clearMedicationSchedule(userId, userMedicationId);
	}

	public MedicationCalendarResponse getMedicationCalendar(Long userId, int year, int month) {
		requireUserId(userId);
		YearMonth yearMonth = requireYearMonth(year, month);
		LocalDate monthStart = yearMonth.atDay(1);
		LocalDate monthEnd = yearMonth.atEndOfMonth();
		List<UserMedicationRow> candidates = medicationDao.findScheduleCandidates(userId, monthStart, monthEnd);
		List<MedicationCalendarDay> days = new ArrayList<>();

		for (LocalDate date = monthStart; !date.isAfter(monthEnd); date = date.plusDays(1)) {
			LocalDate target = date;
			List<ScheduledMedicationItem> medications = candidates.stream().filter(row -> isScheduledOn(row, target))
					.map(this::toScheduledMedicationItem).toList();
			days.add(new MedicationCalendarDay(target, medications));
		}

		return new MedicationCalendarResponse(yearMonth.getYear(), yearMonth.getMonthValue(), days);
	}

	public List<ScheduledMedicationItem> getScheduledMedications(Long userId, LocalDate date) {
		requireUserId(userId);
		LocalDate target = requireDate(date, "date");
		return medicationDao.findScheduleCandidates(userId, target, target).stream()
				.filter(row -> isScheduledOn(row, target)).map(this::toScheduledMedicationItem).toList();
	}

	@Transactional
	public void deleteUserMedication(Long userId, Long userMedicationId) {
		requireUserId(userId);
		requireUserMedicationId(userMedicationId);
		medicationDao.clearUserMedicationFavorite(userId, userMedicationId);
		medicationDao.deleteUserMedicationIfUnused(userId, userMedicationId);
	}

	private UserMedicationItem toUserMedicationItem(UserMedicationRow row) {
		return new UserMedicationItem(row.userMedicationId(), row.medicationId(), row.entpName(), row.itemName(),
				row.itemSeq(), row.efcyQesitm(), row.useMethodQesitm(), row.atpnWarnQesitm(), row.atpnQesitm(),
				row.intrcQesitm(), row.seQesitm(), row.depositMethodQesitm(), row.itemImage(), row.openDe(),
				row.updateDe(), row.source(), row.dosage(), row.doseTime(), row.memo(), row.startDate(), row.endDate(),
				row.intervalDays(), readDoseTimes(row.doseTimesJson()), row.favorite());
	}

	private ScheduledMedicationItem toScheduledMedicationItem(UserMedicationRow row) {
		return new ScheduledMedicationItem(row.userMedicationId(), row.medicationId(), row.itemSeq(), row.itemName(),
				row.entpName(), row.dosage(), readDoseTimes(row.doseTimesJson()), row.atpnWarnQesitm(),
				row.atpnQesitm(), row.intrcQesitm(), row.seQesitm());
	}

	private boolean isScheduledOn(UserMedicationRow row, LocalDate date) {
		if (row.startDate() == null || row.intervalDays() == null || row.intervalDays() <= 0) {
			return false;
		}
		if (date.isBefore(row.startDate()) || (row.endDate() != null && date.isAfter(row.endDate()))) {
			return false;
		}

		long days = ChronoUnit.DAYS.between(row.startDate(), date);
		return days >= 0 && days % row.intervalDays() == 0;
	}

	private void validateSchedule(LocalDate startDate, LocalDate endDate, Integer intervalDays, List<String> doseTimes,
			boolean optional) {
		boolean empty = startDate == null && endDate == null && intervalDays == null
				&& (doseTimes == null || doseTimes.isEmpty());
		if (optional && empty) {
			return;
		}

		requireDate(startDate, "startDate");
		if (intervalDays == null || intervalDays <= 0) {
			throw new IllegalArgumentException("intervalDays must be positive.");
		}
		if (endDate != null && endDate.isBefore(startDate)) {
			throw new IllegalArgumentException("endDate must not be before startDate.");
		}
		if (doseTimes == null || doseTimes.isEmpty()) {
			throw new IllegalArgumentException("doseTimes is required.");
		}
		for (String doseTime : doseTimes) {
			if (doseTime == null || !DOSE_TIMES.contains(doseTime)) {
				throw new IllegalArgumentException("doseTimes must contain only " + DOSE_TIMES + ".");
			}
		}
	}

	private List<String> readDoseTimes(String json) {
		if (json == null || json.isBlank()) {
			return List.of();
		}
		try {
			return objectMapper.readValue(json, new TypeReference<List<String>>() {
			});
		} catch (JsonProcessingException exception) {
			throw new IllegalStateException("doseTimes json parse failed.", exception);
		}
	}

	private String writeDoseTimes(List<String> doseTimes) {
		if (doseTimes == null || doseTimes.isEmpty()) {
			return null;
		}
		try {
			return objectMapper.writeValueAsString(doseTimes);
		} catch (JsonProcessingException exception) {
			throw new IllegalStateException("doseTimes json write failed.", exception);
		}
	}

	private String trimToNull(String value) {
		if (value == null) {
			return null;
		}
		String trimmed = value.trim();
		return trimmed.isEmpty() ? null : trimmed;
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

	private void requireUserMedicationId(Long userMedicationId) {
		if (userMedicationId == null || userMedicationId <= 0) {
			throw new IllegalArgumentException("userMedicationId is required.");
		}
	}

	private LocalDate requireDate(LocalDate date, String name) {
		if (date == null) {
			throw new IllegalArgumentException(name + " is required.");
		}

		return date;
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

	private YearMonth requireYearMonth(int year, int month) {
		if (year < 2000 || year > 2100) {
			throw new IllegalArgumentException("year is out of range.");
		}
		if (month < 1 || month > 12) {
			throw new IllegalArgumentException("month is out of range.");
		}

		return YearMonth.of(year, month);
	}
}
