package com.medimeal.backend.domain.food.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.medimeal.backend.domain.food.dto.FoodDetailData;
import com.medimeal.backend.domain.food.dto.FoodDetailResponse;
import com.medimeal.backend.domain.food.dto.FoodSummaryResponse;
import com.medimeal.backend.domain.food.dao.FoodDao;

@Service
public class DatabaseFoodDataProvider implements FoodDataProvider {

	private final FoodDao foodDao;

	public DatabaseFoodDataProvider(FoodDao foodDao) {
		this.foodDao = foodDao;
	}

	@Override
	public List<FoodSummaryResponse> search(String keyword, int offset, int size) {
		return foodDao.searchFoods(keyword, normalizeSearchKeyword(keyword), fulltextQuery(keyword), offset, size);
	}

	@Override
	public int count(String keyword) {
		return foodDao.countFoods(keyword, normalizeSearchKeyword(keyword), fulltextQuery(keyword));
	}

	// ngram FULLTEXT BOOLEAN 검색용 구문. 따옴표로 감싸 부분 일치(substring) 의미를 유지하고
	// +,- 같은 연산자 문자를 무력화한다. 2글자 미만이면 ngram 토큰이 없어 null 반환(매퍼가 LIKE로 폴백).
	private String fulltextQuery(String keyword) {
		if (keyword == null) {
			return null;
		}
		String trimmed = keyword.trim();
		if (trimmed.codePointCount(0, trimmed.length()) < 2) {
			return null;
		}
		return "\"" + trimmed.replace("\"", " ") + "\"";
	}

	@Override
	public FoodDetailResponse getDetail(Long foodId) {
		FoodDetailData data = foodDao.findFoodById(foodId);
		return data == null ? null : data.toResponse();
	}

	public FoodDetailResponse getDetailByFoodCode(String foodCd) {
		FoodDetailData data = foodDao.findFoodByFoodCode(foodCd);
		return data == null ? null : data.toResponse();
	}

	private String normalizeSearchKeyword(String keyword) {
		if (keyword == null) {
			return null;
		}
		return keyword.toLowerCase().replaceAll("^\\s*[\\(\\[].*?[\\)\\]]\\s*", "")
				.replaceAll("[\\(\\[].*?[\\)\\]]", " ")
				.replaceAll("([0-9]+(\\.[0-9]+)?)(g|kg|ml|l|mg|kcal|개입|봉|팩|pack|pk|ea)", " ")
				.replaceAll("(x|×)[0-9]+", " ")
				.replaceAll(
						"(프리미엄|premium|유기농|무농약|국산|국내산|수입산|냉동|냉장|간편식|간편|오리지널|original|클래식|classic|크리미|고소한|달콤한|새콤한|바삭한|촉촉한|맛있는|정통|웰빙|추천|베스트|best|1\\+1|2\\+1)",
						" ")
				.replaceAll("[^0-9a-z가-힣]+", "");
	}
}
