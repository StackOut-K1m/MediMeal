package com.medimeal.backend.domain.social.controller;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.medimeal.backend.domain.social.dto.SocialSignupConfirmRequest;
import com.medimeal.backend.domain.social.dto.SocialUserProfile;
import com.medimeal.backend.domain.social.service.SocialAccountService;
import com.medimeal.backend.domain.social.service.SocialPendingSignupService;
import com.medimeal.backend.domain.social.service.EmailAlreadyExistsException;
import com.medimeal.backend.domain.user.dao.UserProfilesDao;

@RestController
@RequestMapping("/api/auth/social/signup")
public class SocialSignupController {

	private final SocialPendingSignupService pendingSignupService;
	private final SocialAccountService socialAccountService;
	private final UserProfilesDao userProfilesDao;

	public SocialSignupController(SocialPendingSignupService pendingSignupService,
			SocialAccountService socialAccountService, UserProfilesDao userProfilesDao) {
		this.pendingSignupService = pendingSignupService;
		this.socialAccountService = socialAccountService;
		this.userProfilesDao = userProfilesDao;
	}

	@Transactional
	@PostMapping("/confirm")
	public Map<String, String> confirm(@RequestBody SocialSignupConfirmRequest request) {
		if (!request.termsAccepted() || !request.privacyAccepted()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "이용약관과 개인정보 처리방침에 동의해 주세요.");
		}
		SocialPendingSignupService.PendingSignup pending = pendingSignupService.consume(request.token());
		if (pending == null) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "소셜 회원가입 정보가 만료되었습니다. 다시 진행해 주세요.");
		}
		SocialUserProfile profile = pending.profile();
		if (socialAccountService.socialAccountExists(pending.provider(), profile.getProviderUserId())) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "이미 가입된 소셜 계정입니다.");
		}
		String contactEmail = firstText(request.contactEmail(), profile.getEmail());
		if (contactEmail == null) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "알림과 계정 안내에 사용할 이메일을 입력해 주세요.");
		}
		if (!contactEmail.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "올바른 이메일 주소를 입력해 주세요.");
		}
		long userId;
		try {
			userId = socialAccountService.findOrCreateUser(pending.provider(), profile);
		} catch (EmailAlreadyExistsException exception) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"이미 같은 이메일의 계정이 있습니다. 기존 계정으로 로그인한 뒤 소셜 계정을 연결해 주세요.");
		}
		socialAccountService.upsertSocialAccount(pending.provider(), userId, profile);
		userProfilesDao.initContactEmail(userId, contactEmail);
		return Map.of("message", "소셜 회원가입이 완료되었습니다.", "provider", pending.provider());
	}

	private String firstText(String first, String second) {
		if (first != null && !first.isBlank()) return first.trim();
		if (second != null && !second.isBlank()) return second.trim();
		return null;
	}
}
