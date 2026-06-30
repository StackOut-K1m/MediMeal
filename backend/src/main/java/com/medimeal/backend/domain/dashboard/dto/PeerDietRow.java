package com.medimeal.backend.domain.dashboard.dto;

import java.time.LocalDate;

public class PeerDietRow {
	private Long userId;
	private LocalDate dietDate;
	private String consumedFoods;
	private String currentMedications;
	private Double targetCalories;
	private Double targetProtein;
	private Double targetSodium;

	public Long getUserId() { return userId; }
	public void setUserId(Long userId) { this.userId = userId; }
	public LocalDate getDietDate() { return dietDate; }
	public void setDietDate(LocalDate dietDate) { this.dietDate = dietDate; }
	public String getConsumedFoods() { return consumedFoods; }
	public void setConsumedFoods(String consumedFoods) { this.consumedFoods = consumedFoods; }
	public String getCurrentMedications() { return currentMedications; }
	public void setCurrentMedications(String currentMedications) { this.currentMedications = currentMedications; }
	public Double getTargetCalories() { return targetCalories; }
	public void setTargetCalories(Double targetCalories) { this.targetCalories = targetCalories; }
	public Double getTargetProtein() { return targetProtein; }
	public void setTargetProtein(Double targetProtein) { this.targetProtein = targetProtein; }
	public Double getTargetSodium() { return targetSodium; }
	public void setTargetSodium(Double targetSodium) { this.targetSodium = targetSodium; }
}
