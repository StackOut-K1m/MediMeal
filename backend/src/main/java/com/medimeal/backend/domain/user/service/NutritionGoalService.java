package com.medimeal.backend.domain.user.service;

import java.time.LocalDate;
import java.time.Period;
import java.time.format.DateTimeParseException;

import org.springframework.stereotype.Service;

import com.medimeal.backend.domain.user.dao.UserProfilesDao;
import com.medimeal.backend.domain.user.dto.NutritionGoalRequest;
import com.medimeal.backend.domain.user.dto.NutritionGoalResponse;
import com.medimeal.backend.domain.user.dto.UserProfileResponse;

@Service
public class NutritionGoalService {

	// 프로필이 부족할 때 사용하는 기본 목표값
	private static final double DEFAULT_CALORIES = 2000;
	private static final double DEFAULT_SODIUM = 1500; // 나트륨 목표 기본값(KDRIs 충분섭취량 AI, 19~64세)
	private static final int DEFAULT_AGE = 30;
	private static final double MIN_CALORIES = 1000; // 안전 하한
	// 건강 목표별 에너지 가감 (kcal)
	private static final double DIET_DELTA = -500;
	private static final double MUSCLE_DELTA = 350;

	private final UserService userService;
	private final UserProfilesDao userProfilesDao;

	public NutritionGoalService(UserService userService, UserProfilesDao userProfilesDao) {
		this.userService = userService;
		this.userProfilesDao = userProfilesDao;
	}

	public NutritionGoalResponse getGoal(Long userId) {
		requireUserId(userId);
		UserProfileResponse profile = userService.getProfileById(userId);
		NutritionGoalRequest auto = computeAuto(profile);
		NutritionGoalRequest override = userProfilesDao.findTargets(userId);

		boolean custom = override != null && (override.calories() != null || override.carbohydrate() != null
				|| override.protein() != null || override.fat() != null || override.sodium() != null);

		return new NutritionGoalResponse(pick(override, auto, NutritionGoalRequest::calories),
				pick(override, auto, NutritionGoalRequest::carbohydrate),
				pick(override, auto, NutritionGoalRequest::protein), pick(override, auto, NutritionGoalRequest::fat),
				pick(override, auto, NutritionGoalRequest::sodium), custom);
	}

	public NutritionGoalResponse saveGoal(Long userId, NutritionGoalRequest request) {
		requireUserId(userId);
		if (request == null) {
			throw new IllegalArgumentException("nutrition goal is required.");
		}

		userProfilesDao.updateTargets(userId, request.calories(), request.carbohydrate(), request.protein(),
				request.fat(), request.sodium());
		return getGoal(userId);
	}

	// 한국인 영양소 섭취기준(KDRIs) 기반 자동 추천.
	// 에너지: KDRIs 성인 에너지필요추정량(EER) 추정식 + 신체활동계수(PA)
	// 다량영양소: 에너지적정비율(AMDR, 탄 55~65% / 단 7~20% / 지 15~30%)
	// 건강 목표: 감량 -500kcal / 증량 +350kcal
	private NutritionGoalRequest computeAuto(UserProfileResponse profile) {
		Double height = profile == null ? null : profile.getHeight();
		Double weight = profile == null ? null : profile.getWeight();
		String goal = profile == null ? null : profile.getHealthGoal();
		int age = resolveAge(profile == null ? null : profile.getBirthDate());

		if (height == null || weight == null || height <= 0 || weight <= 0) {
			// 키·몸무게가 없으면 일반 성인 기준 기본 에너지에 목표만 반영
			return macroSplit(applyGoal(DEFAULT_CALORIES, goal), null, goal, age);
		}

		double heightM = height / 100.0;
		double pa = activityCoefficient(profile.getGender(), profile.getActivityLevel());
		double eer;
		if ("FEMALE".equalsIgnoreCase(profile.getGender())) {
			eer = 354 - 6.91 * age + pa * (9.36 * weight + 726 * heightM);
		} else {
			eer = 662 - 9.53 * age + pa * (15.91 * weight + 539.6 * heightM);
		}
		return macroSplit(applyGoal(eer, goal), weight, goal, age);
	}

	// 건강 목표에 따른 에너지 가감
	private double applyGoal(double eer, String goal) {
		double calories = eer;
		if ("DIET".equalsIgnoreCase(goal)) {
			calories = eer + DIET_DELTA;
		} else if ("MUSCLE".equalsIgnoreCase(goal)) {
			calories = eer + MUSCLE_DELTA;
		}
		return Math.max(MIN_CALORIES, calories);
	}

	// AMDR 범위 내 배분: 단백질은 체중 기반 g/kg(목표별), 지방 25%, 탄수는 나머지.
	// (탄단 4kcal/g, 지방 9kcal/g)
	private NutritionGoalRequest macroSplit(double calories, Double weight, String goal, int age) {
		double proteinKcal;
		if (weight != null && weight > 0) {
			proteinKcal = proteinPerKg(goal) * weight * 4;
		} else {
			proteinKcal = calories * 0.15;
		}
		// 단백질을 AMDR 7~20%로 클램프
		proteinKcal = clamp(proteinKcal, calories * 0.07, calories * 0.20);

		double fatKcal = calories * 0.25; // 지방 25% (15~30% 내)
		double carbKcal = calories - proteinKcal - fatKcal;
		// 탄수화물을 AMDR 55~65%로 클램프하고, 초과·부족분은 지방에서 흡수
		double carbMin = calories * 0.55;
		double carbMax = calories * 0.65;
		if (carbKcal < carbMin) {
			fatKcal -= (carbMin - carbKcal);
			carbKcal = carbMin;
		} else if (carbKcal > carbMax) {
			fatKcal += (carbKcal - carbMax);
			carbKcal = carbMax;
		}

		return new NutritionGoalRequest(round(calories), round(carbKcal / 4), round(proteinKcal / 4),
				round(fatKcal / 9), sodiumTarget(age));
	}

	// KDRIs 나트륨 충분섭취량(AI) — 나이가 많을수록 낮다.
	private double sodiumTarget(int age) {
		if (age >= 75) {
			return 1100; // 75세 이상
		}
		if (age >= 65) {
			return 1300; // 65~74세
		}
		return DEFAULT_SODIUM; // 19~64세 1500
	}

	// 목표별 단백질 권장량 (g/kg). 유지는 KDRIs 권장섭취량 0.91 g/kg 이상인 1.0 적용.
	private double proteinPerKg(String goal) {
		if ("DIET".equalsIgnoreCase(goal)) {
			return 1.2;
		}
		if ("MUSCLE".equalsIgnoreCase(goal)) {
			return 1.6;
		}
		return 1.0;
	}

	// KDRIs 성인 신체활동계수(PA) — 앱 활동량 4단계 매핑 (남/여)
	private double activityCoefficient(String gender, String activityLevel) {
		boolean female = "FEMALE".equalsIgnoreCase(gender);
		String level = activityLevel == null ? "" : activityLevel.toUpperCase();
		return switch (level) {
		case "LOW" -> 1.0; // 비활동적
		case "HIGH" -> female ? 1.27 : 1.25; // 활동적
		case "VERY_HIGH" -> female ? 1.45 : 1.48; // 매우 활동적
		default -> female ? 1.12 : 1.11; // 저활동적 (보통/미설정, 한국 성인 평균)
		};
	}

	private double clamp(double value, double lo, double hi) {
		return Math.max(lo, Math.min(hi, value));
	}

	private int resolveAge(String birthDate) {
		if (birthDate == null || birthDate.isBlank()) {
			return DEFAULT_AGE;
		}
		try {
			LocalDate birth = LocalDate.parse(birthDate.substring(0, 10));
			int age = Period.between(birth, LocalDate.now()).getYears();
			return age > 0 ? age : DEFAULT_AGE;
		} catch (DateTimeParseException | IndexOutOfBoundsException exception) {
			return DEFAULT_AGE;
		}
	}

	private Double pick(NutritionGoalRequest override, NutritionGoalRequest auto,
			java.util.function.Function<NutritionGoalRequest, Double> getter) {
		Double overrideValue = override == null ? null : getter.apply(override);
		return overrideValue != null ? overrideValue : getter.apply(auto);
	}

	private double round(double value) {
		return Math.round(value);
	}

	private void requireUserId(Long userId) {
		if (userId == null || userId <= 0) {
			throw new IllegalArgumentException("userId is required.");
		}
	}
}
