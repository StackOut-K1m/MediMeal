package com.medimeal.backend.domain.social.service;

import org.springframework.stereotype.Service;

import com.medimeal.backend.domain.social.dao.SocialAccountDao;
import com.medimeal.backend.domain.user.dao.UserDao;
import com.medimeal.backend.domain.social.dto.SocialUserProfile;

@Service
public class SocialAccountService {

	private final UserDao userDao;
	private final SocialAccountDao socialAccountDao;

	public SocialAccountService(UserDao userDao, SocialAccountDao socialAccountDao) {
		this.userDao = userDao;
		this.socialAccountDao = socialAccountDao;
	}

	public boolean socialAccountExists(String provider, String providerUserId) {
		return socialAccountDao.exists(provider, providerUserId);
	}

	// 소셜 계정은 provider_user_id를 우선으로 찾고, 없으면 email로 기존 회원과 연결한다.
	public long findOrCreateUser(String provider, SocialUserProfile profile) {
		Long socialUserId = socialAccountDao.findUserId(provider, profile.providerUserId());
		if (socialUserId != null) {
			userDao.updateSocialUser(socialUserId, profile.email(), profile.nickname(), profile.profileImageUrl());
			return socialUserId;
		}

		Long userId = userDao.findIdByEmail(profile.email());
		if (userId != null) {
			throw new EmailAlreadyExistsException(profile.email());
		}

		return userDao.insertSocialUser(profile.email(), profile.nickname(), profile.profileImageUrl());
	}

	public void upsertSocialAccount(String provider, long userId, SocialUserProfile profile) {
		if (socialAccountDao.exists(provider, profile.providerUserId())) {
			socialAccountDao.updateEmail(provider, profile.providerUserId(), profile.email());
			return;
		}

		socialAccountDao.insert(userId, provider, profile.providerUserId(), profile.email());
	}
}
