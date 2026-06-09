package com.medimeal.backend.domain.diet.client;

import java.util.Map;

public interface DietUserClient {

	Map<String, Object> getUserProfile(Long userId);
}
