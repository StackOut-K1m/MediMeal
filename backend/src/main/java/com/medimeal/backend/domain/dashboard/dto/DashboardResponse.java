package com.medimeal.backend.domain.dashboard.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record DashboardResponse(
	LocalDate date,
	String userName,
	Summary summary,
	Weight weight,
	List<RoutinePoint> routine,
	PeerComparison peerComparison,
	YesterdayMeals yesterdayMeals,
	Medication medication,
	Advice advice,
	Goals goals
) {
	public record Summary(int mealCount, int mealGoal, double calories, double calorieGoal,
		int medicationCompleted, int medicationTotal, int streak) {
	}

	// 루틴 차트의 칼로리·단백질·나트륨을 목표 대비(%)로 그리기 위한 일일 목표값.
	public record Goals(double calories, double protein, double sodium) {
	}

	public record Weight(Double current, Double target, Double weeklyChange, List<WeightPoint> points) {
	}

	public record WeightPoint(LocalDate date, double weight) {
	}

	public record RoutinePoint(LocalDate date, Double nutritionAchievement, Double calories,
		Double protein, Double sodium, Double medicationCompletion, int streak) {
	}

	public record PeerComparison(boolean available, String groupLabel, int sampleSize,
		List<ComparisonMetric> metrics) {
	}

	public record ComparisonMetric(String key, String label, double mine, double group, String unit,
		boolean lowerIsBetter) {
	}

	public record YesterdayMeals(LocalDate date, double calories, double calorieGoal, double protein,
		double proteinGoal, double sodium, double sodiumGoal, List<MealGroup> meals) {
	}

	public record MealGroup(String key, String label, double calories, List<FoodItem> items) {
	}

	public record FoodItem(String name, String amount, double calories) {
	}

	public record Medication(int completed, int total, List<MedicationItem> items) {
	}

	public record MedicationItem(String id, String name, String dosage, String time, boolean taken,
		boolean scheduled) {
	}

	public record Advice(boolean available, boolean stale, boolean canGenerate, String headline, List<String> evidence,
		List<String> actions, String disclaimer, LocalDateTime generatedAt) {
	}
}
