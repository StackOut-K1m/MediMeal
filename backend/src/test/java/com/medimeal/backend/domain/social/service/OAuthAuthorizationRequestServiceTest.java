package com.medimeal.backend.domain.social.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.server.ResponseStatusException;

class OAuthAuthorizationRequestServiceTest {

	@Test
	void stateIsRandomAndSingleUse() {
		OAuthAuthorizationRequestService service = new OAuthAuthorizationRequestService();
		MockHttpServletRequest request = new MockHttpServletRequest();

		var first = service.begin("GOOGLE", "login", null, request);
		var second = service.begin("GOOGLE", "login", null, request);

		assertNotEquals(first.state(), second.state());
		assertEquals(first, service.consume("GOOGLE", first.state(), request));
		assertThrows(ResponseStatusException.class, () -> service.consume("GOOGLE", first.state(), request));
	}

	@Test
	void stateCannotBeUsedForAnotherProvider() {
		OAuthAuthorizationRequestService service = new OAuthAuthorizationRequestService();
		MockHttpServletRequest request = new MockHttpServletRequest();
		var oauth = service.begin("KAKAO", "signup", null, request);

		assertThrows(ResponseStatusException.class, () -> service.consume("NAVER", oauth.state(), request));
	}
}
