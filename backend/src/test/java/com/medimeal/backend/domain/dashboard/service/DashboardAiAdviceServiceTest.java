package com.medimeal.backend.domain.dashboard.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.ObjectProvider;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.medimeal.backend.domain.dashboard.dao.DashboardDao;
import com.medimeal.backend.domain.dashboard.dto.DashboardAiAdviceRow;
import com.medimeal.backend.domain.dashboard.dto.DashboardResponse;
import com.medimeal.backend.domain.diet.dao.DietDao;
import com.medimeal.backend.domain.diet.dto.DietJsonEntry;
import com.medimeal.backend.domain.diet.dto.DietRow;
import com.medimeal.backend.domain.diet.service.DietJsonService;
import com.medimeal.backend.domain.user.dto.NutritionGoalResponse;
import com.medimeal.backend.domain.user.dto.UserProfileResponse;
import com.medimeal.backend.domain.user.service.NutritionGoalService;
import com.medimeal.backend.domain.user.service.UserService;

class DashboardAiAdviceServiceTest {

	@Test
	void generateAdviceReusesStoredResultForSameInput() {
		Long userId = 1L;
		LocalDate date = LocalDate.of(2026, 6, 22);
		UserService userService = mock(UserService.class);
		NutritionGoalService nutritionGoalService = mock(NutritionGoalService.class);
		DietDao dietDao = mock(DietDao.class);
		DietJsonService dietJsonService = mock(DietJsonService.class);
		DashboardDao dashboardDao = mock(DashboardDao.class);
		@SuppressWarnings("unchecked")
		ObjectProvider<ChatClient.Builder> provider = mock(ObjectProvider.class);
		ChatClient.Builder builder = mock(ChatClient.Builder.class);
		ChatClient client = mock(ChatClient.class);
		ChatClient.ChatClientRequestSpec request = mock(ChatClient.ChatClientRequestSpec.class);
		ChatClient.CallResponseSpec response = mock(ChatClient.CallResponseSpec.class);

		UserProfileResponse profile = new UserProfileResponse();
		profile.setBirthDate("1995-01-01");
		profile.setGender("MALE");
		profile.setHeight(175.0);
		profile.setWeight(70.0);
		when(userService.getProfileById(userId)).thenReturn(profile);
		when(nutritionGoalService.getGoal(userId))
			.thenReturn(new NutritionGoalResponse(2000.0, 300.0, 80.0, 55.0, 2000.0, false));

		DietRow row = new DietRow();
		row.setUserId(userId);
		row.setDietDate(date);
		row.setConsumedFoods("[]");
		when(dietDao.findByUserIdAndDateRange(userId, date.minusDays(6), date)).thenReturn(List.of(row));
		when(dietJsonService.readEntries("[]")).thenReturn(List.of(new DietJsonEntry("LUNCH", "manual", Map.of(
			"name", "현미밥",
			"quantity", 1,
			"nutrients", Map.of("calories", 310, "carbohydrate", 68, "protein", 6, "fat", 2, "sodium", 5)
		))));

		when(provider.getIfAvailable()).thenReturn(builder);
		when(builder.build()).thenReturn(client);
		when(client.prompt()).thenReturn(request);
		when(request.system(anyString())).thenReturn(request);
		when(request.user(anyString())).thenReturn(request);
		when(request.call()).thenReturn(response);
		when(response.content()).thenReturn("""
			{"headline":"균형을 조금 더 채워 보세요.","evidence":["최근 1일 기록 기준"],"actions":["단백질 반찬을 더해 보세요."]}
			""");

		AtomicReference<String> inputHash = new AtomicReference<>();
		AtomicReference<String> adviceJson = new AtomicReference<>();
		when(dashboardDao.findAiAdvice(userId, date)).thenAnswer(ignored -> inputHash.get() == null ? null
			: new DashboardAiAdviceRow(1L, userId, date, inputHash.get(), "dashboard-advice-v1", "gpt-test",
				adviceJson.get(), LocalDateTime.of(2026, 6, 22, 12, 0)));
		org.mockito.Mockito.doAnswer(invocation -> {
			inputHash.set(invocation.getArgument(2));
			adviceJson.set(invocation.getArgument(5));
			return null;
		}).when(dashboardDao).upsertAiAdvice(eq(userId), eq(date), anyString(), anyString(), anyString(), anyString());

		DashboardAiAdviceService service = new DashboardAiAdviceService(provider, userService,
			nutritionGoalService, dietDao, dietJsonService, dashboardDao,
			new ObjectMapper().findAndRegisterModules(), "test-key", "gpt-test");

		DashboardResponse.Advice first = service.generateAdvice(userId, date);
		DashboardResponse.Advice second = service.generateAdvice(userId, date);

		assertTrue(first.available());
		assertFalse(first.stale());
		assertEquals(first, second);
		verify(builder, times(1)).build();
		verify(dashboardDao, times(1)).upsertAiAdvice(userId, date, inputHash.get(),
			"dashboard-advice-v1", "gpt-test", adviceJson.get());
	}
}
