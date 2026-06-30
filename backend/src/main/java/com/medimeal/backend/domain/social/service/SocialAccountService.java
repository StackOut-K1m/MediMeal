package com.medimeal.backend.domain.social.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.medimeal.backend.domain.social.dao.SocialAccountDao;
import com.medimeal.backend.domain.social.dto.SocialUserProfile;
import com.medimeal.backend.domain.user.dao.UserDao;
import com.medimeal.backend.domain.user.dto.UserInsert;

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
		Long socialUserId = socialAccountDao.findUserId(provider, profile.getProviderUserId());
		if (socialUserId != null) {
			return socialUserId;
		}

		Long userId = userDao.findIdByEmail(profile.getEmail());
		if (userId != null) {
			throw new EmailAlreadyExistsException(profile.getEmail());
		}

		UserInsert newUser = new UserInsert();
		newUser.setEmail(profile.getEmail());
		newUser.setName(profile.getNickname());
		newUser.setProfileImageUrl(profile.getProfileImageUrl());
		userDao.insertSocialUser(newUser);
		return newUser.getId();
	}

	public void linkAccount(String provider, long userId, SocialUserProfile profile) {
		Long linkedUserId = socialAccountDao.findUserId(provider, profile.getProviderUserId());
		if (linkedUserId != null && linkedUserId != userId) {
			throw new IllegalArgumentException("이미 다른 MediMeal 계정에 연결된 소셜 계정입니다.");
		}
		if (linkedUserId == null) {
			socialAccountDao.insert(userId, provider, profile.getProviderUserId(), profile.getEmail());
		} else {
			socialAccountDao.updateEmail(provider, profile.getProviderUserId(), profile.getEmail());
		}
	}

	public List<String> findProviders(Long userId) {
		return socialAccountDao.findProvidersByUserId(userId);
	}

	public void upsertSocialAccount(String provider, long userId, SocialUserProfile profile) {
		if (socialAccountDao.exists(provider, profile.getProviderUserId())) {
			socialAccountDao.updateEmail(provider, profile.getProviderUserId(), profile.getEmail());
			return;
		}

		socialAccountDao.insert(userId, provider, profile.getProviderUserId(), profile.getEmail());
	}
}
