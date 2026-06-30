package com.medimeal.backend.domain.diet.dto;

import java.time.LocalDate;

public class DietRow {

	private Long id;
	private Long userId;
	private LocalDate dietDate;
	private String consumedFoods;
	private String currentMedications;

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public Long getUserId() {
		return userId;
	}

	public void setUserId(Long userId) {
		this.userId = userId;
	}

	public LocalDate getDietDate() {
		return dietDate;
	}

	public void setDietDate(LocalDate dietDate) {
		this.dietDate = dietDate;
	}

	public String getConsumedFoods() {
		return consumedFoods;
	}

	public void setConsumedFoods(String consumedFoods) {
		this.consumedFoods = consumedFoods;
	}

	public String getCurrentMedications() {
		return currentMedications;
	}

	public void setCurrentMedications(String currentMedications) {
		this.currentMedications = currentMedications;
	}
}
