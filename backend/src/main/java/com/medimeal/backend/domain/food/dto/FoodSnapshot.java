package com.medimeal.backend.domain.food.dto;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;

// 직렬화(raw_payload 생성)는 필드만 사용하고 getter는 제외한다.
// 매핑 안 된 API 필드는 @JsonAnySetter로 extra에 모아 raw_payload에 원본 그대로 보존한다.
@JsonAutoDetect(fieldVisibility = JsonAutoDetect.Visibility.ANY, getterVisibility = JsonAutoDetect.Visibility.NONE, isGetterVisibility = JsonAutoDetect.Visibility.NONE)
public class FoodSnapshot {
	private static final double MAX_SERVING_WEIGHT_G = 2000.0;
	private static final Pattern SERVING_WEIGHT_PATTERN = Pattern.compile("([0-9]+(?:[.,][0-9]+)?)\\s*(?:g|그램|ml|밀리리터)",
			Pattern.CASE_INSENSITIVE);

	@JsonIgnore
	private Long id;
	@JsonIgnore
	private String source;
	@JsonIgnore
	private final Map<String, Object> extra = new LinkedHashMap<>();

	@JsonProperty("FOOD_CD")
	private String foodCd;
	@JsonProperty("FOOD_NM_KR")
	private String foodNmKr;
	@JsonProperty("FOOD_CAT1_NM")
	private String foodCat1Nm;
	@JsonProperty("SERVING_SIZE")
	private String servingSize;
	@JsonProperty("Z10500")
	private String totalWeight;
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

	@JsonAnySetter
	public void putExtra(String key, Object value) {
		extra.put(key, value);
	}

	@JsonAnyGetter
	public Map<String, Object> anyFields() {
		return extra;
	}

	public FoodSummaryResponse toSummaryResponse() {
		return new FoodSummaryResponse(id, foodCd, foodNmKr, foodCat1Nm, parseServingSizeNumber(), parseServingUnit(),
				getServingWeight(), parseNumber(energyKcalValue), parseNumber(carbohydrateValue),
				parseNumber(proteinValue), parseNumber(fatValue), parseNumber(sodiumValue), sourceOrDefault());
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

	public String getTotalWeight() {
		return totalWeight;
	}

	// 1회 제공량(g): 영양성분 기준량 우선 → 정상 범위의 총 중량 → 카테고리 기본값 → 100
	public Double getServingWeight() {
		Double fromServingSize = parseServingWeight();
		if (isPlausibleServingWeight(fromServingSize)) {
			return fromServingSize;
		}
		Double fromTotal = parseNumber(totalWeight == null ? null : totalWeight.replaceAll("[^0-9.,-]", ""));
		if (isPlausibleServingWeight(fromTotal)) {
			return fromTotal;
		}
		return categoryDefaultWeight();
	}

	private Double parseServingWeight() {
		if (servingSize == null || servingSize.isBlank()) {
			return null;
		}
		Matcher matcher = SERVING_WEIGHT_PATTERN.matcher(servingSize);
		return matcher.find() ? parseNumber(matcher.group(1)) : null;
	}

	private boolean isPlausibleServingWeight(Double value) {
		return value != null && value > 0 && value <= MAX_SERVING_WEIGHT_G;
	}

	private Double categoryDefaultWeight() {
		if (foodCat1Nm == null) {
			return 100.0;
		}
		return switch (foodCat1Nm) {
		case "밥류" -> 210.0;
		case "면 및 만두류" -> 300.0;
		case "국 및 탕류" -> 300.0;
		case "찌개 및 전골류" -> 250.0;
		case "구이류" -> 150.0;
		case "볶음류" -> 200.0;
		case "음료 및 차류" -> 200.0;
		default -> 100.0;
		};
	}

	public String getSourceOrDefault() {
		return sourceOrDefault();
	}

	public FoodDetailResponse toDetailResponse() {
		return new FoodDetailResponse(id, foodCd, foodNmKr, foodCat1Nm, parseServingSizeNumber(), parseServingUnit(),
				getServingWeight(),
				new FoodNutrientDto(parseNumber(energyKcalValue), parseNumber(carbohydrateValue),
						parseNumber(proteinValue), parseNumber(fatValue), parseNumber(sodiumValue),
						parseNumber(sugarsValue)),
				sourceOrDefault());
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

	public String getServingSize() {
		return servingSize;
	}

	public void setServingSize(String servingSize) {
		this.servingSize = servingSize;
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

	public String getSource() {
		return source;
	}

	public void setSource(String source) {
		this.source = source;
	}
}
