package com.medimeal.backend.domain.food.dto;

import java.util.Map;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public class FoodSnapshot {

	private Long id;
	private String rawPayload;
	private String source;

	@JsonProperty("FOOD_CD")
	private String foodCd;
	@JsonProperty("FOOD_NM_KR")
	private String foodNmKr;
	@JsonProperty("FOOD_CAT1_NM")
	private String foodCat1Nm;
	@JsonProperty("FOOD_CAT2_NM")
	private String foodCat2Nm;
	@JsonProperty("FOOD_CAT3_NM")
	private String foodCat3Nm;
	@JsonProperty("SERVING_SIZE")
	private String servingSize;
	@JsonProperty("ITEM_REPORT_NO")
	private String itemReportNo;
	@JsonProperty("MAKER_NM")
	private String makerNm;
	@JsonProperty("RESEARCH_YMD")
	private String researchYmd;
	@JsonProperty("UPDATE_DATE")
	private String updateDate;
	@JsonProperty("AMT_NUM1")
	private String energyKcalValue;
	@JsonProperty("AMT_NUM3")
	private String proteinValue;
	@JsonProperty("AMT_NUM4")
	private String fatValue;
	@JsonProperty("AMT_NUM6")
	private String carbohydrateValue;
	@JsonProperty("AMT_NUM7")
	private String sugarsValue;
	@JsonProperty("AMT_NUM13")
	private String sodiumValue;

	public void attachRawPayload(Map<String, Object> rawPayload, com.fasterxml.jackson.databind.ObjectMapper objectMapper) {
		try {
			this.rawPayload = objectMapper.writeValueAsString(rawPayload);
		} catch (com.fasterxml.jackson.core.JsonProcessingException exception) {
			throw new IllegalStateException("food raw payload write failed.", exception);
		}
	}

	public FoodSummaryResponse toSummaryResponse() {
		return new FoodSummaryResponse(
			id,
			foodCd,
			foodNmKr,
			foodCat1Nm,
			parseServingSizeNumber(),
			parseServingUnit(),
			parseNumber(energyKcalValue),
			sourceOrDefault()
		);
	}

	public Double getEnergyKcal() {
		return parseNumber(energyKcalValue);
	}

	public Double getCarbohydrate() {
		return parseNumber(carbohydrateValue);
	}

	public Double getProtein() {
		return parseNumber(proteinValue);
	}

	public Double getFat() {
		return parseNumber(fatValue);
	}

	public Double getSugars() {
		return parseNumber(sugarsValue);
	}

	public Double getSodium() {
		return parseNumber(sodiumValue);
	}

	public String getSourceOrDefault() {
		return sourceOrDefault();
	}

	public FoodDetailResponse toDetailResponse() {
		return new FoodDetailResponse(
			id,
			foodCd,
			foodNmKr,
			foodCat1Nm,
			parseServingSizeNumber(),
			parseServingUnit(),
			new FoodNutrientDto(
				parseNumber(energyKcalValue),
				parseNumber(carbohydrateValue),
				parseNumber(proteinValue),
				parseNumber(fatValue),
				parseNumber(sodiumValue),
				parseNumber(sugarsValue)
			),
			sourceOrDefault()
		);
	}

	private Double parseServingSizeNumber() {
		if (servingSize == null || servingSize.isBlank()) {
			return null;
		}

		String numeric = servingSize.replaceAll("[^0-9.,-]", "");
		return parseNumber(numeric);
	}

	private String parseServingUnit() {
		if (servingSize == null || servingSize.isBlank()) {
			return null;
		}

		String unit = servingSize.replaceAll("[0-9.,\\s-]", "");
		return unit.isBlank() ? null : unit;
	}

	private Double parseNumber(String value) {
		if (value == null || value.isBlank()) {
			return null;
		}

		return Double.valueOf(value.replace(",", "").trim());
	}

	private String sourceOrDefault() {
		return source == null || source.isBlank() ? "FOOD_NTR_CPNT_DB" : source;
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public String getFoodCd() {
		return foodCd;
	}

	public void setFoodCd(String foodCd) {
		this.foodCd = foodCd;
	}

	public String getFoodNmKr() {
		return foodNmKr;
	}

	public void setFoodNmKr(String foodNmKr) {
		this.foodNmKr = foodNmKr;
	}

	public String getFoodCat1Nm() {
		return foodCat1Nm;
	}

	public void setFoodCat1Nm(String foodCat1Nm) {
		this.foodCat1Nm = foodCat1Nm;
	}

	public String getFoodCat2Nm() {
		return foodCat2Nm;
	}

	public void setFoodCat2Nm(String foodCat2Nm) {
		this.foodCat2Nm = foodCat2Nm;
	}

	public String getFoodCat3Nm() {
		return foodCat3Nm;
	}

	public void setFoodCat3Nm(String foodCat3Nm) {
		this.foodCat3Nm = foodCat3Nm;
	}

	public String getServingSize() {
		return servingSize;
	}

	public void setServingSize(String servingSize) {
		this.servingSize = servingSize;
	}

	public String getItemReportNo() {
		return itemReportNo;
	}

	public void setItemReportNo(String itemReportNo) {
		this.itemReportNo = itemReportNo;
	}

	public String getMakerNm() {
		return makerNm;
	}

	public void setMakerNm(String makerNm) {
		this.makerNm = makerNm;
	}

	public String getResearchYmd() {
		return researchYmd;
	}

	public void setResearchYmd(String researchYmd) {
		this.researchYmd = researchYmd;
	}

	public String getUpdateDate() {
		return updateDate;
	}

	public void setUpdateDate(String updateDate) {
		this.updateDate = updateDate;
	}

	public String getEnergyKcalValue() {
		return energyKcalValue;
	}

	public void setEnergyKcalValue(String energyKcalValue) {
		this.energyKcalValue = energyKcalValue;
	}

	public String getProteinValue() {
		return proteinValue;
	}

	public void setProteinValue(String proteinValue) {
		this.proteinValue = proteinValue;
	}

	public String getFatValue() {
		return fatValue;
	}

	public void setFatValue(String fatValue) {
		this.fatValue = fatValue;
	}

	public String getCarbohydrateValue() {
		return carbohydrateValue;
	}

	public void setCarbohydrateValue(String carbohydrateValue) {
		this.carbohydrateValue = carbohydrateValue;
	}

	public String getSugarsValue() {
		return sugarsValue;
	}

	public void setSugarsValue(String sugarsValue) {
		this.sugarsValue = sugarsValue;
	}

	public String getSodiumValue() {
		return sodiumValue;
	}

	public void setSodiumValue(String sodiumValue) {
		this.sodiumValue = sodiumValue;
	}

	public String getRawPayload() {
		return rawPayload;
	}

	public void setRawPayload(String rawPayload) {
		this.rawPayload = rawPayload;
	}

	public String getSource() {
		return source;
	}

	public void setSource(String source) {
		this.source = source;
	}
}
