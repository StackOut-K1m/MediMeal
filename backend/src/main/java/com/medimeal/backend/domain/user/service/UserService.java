package com.medimeal.backend.domain.user.service;

import org.springframework.stereotype.Service;

import com.medimeal.backend.domain.user.dao.UserDao;
import com.medimeal.backend.domain.user.dao.UserProfilesDao;
import com.medimeal.backend.domain.user.dto.UpdateProfileRequest;
import com.medimeal.backend.domain.user.dto.UserProfileResponse;

@Service
public class UserService {

	private final UserDao userDao;
	private final UserProfilesDao userProfilesDao;

	public UserService(UserDao userDao, UserProfilesDao userProfilesDao) {
		this.userDao = userDao;
		this.userProfilesDao = userProfilesDao;
	}

	public UserProfileResponse getProfileById(Long userId) {
		return userDao.findProfileById(userId);
	}

	public UserProfileResponse updateProfile(UpdateProfileRequest req) {
		userProfilesDao.upsert(
			req.userId(),
			req.nickname(), req.phone(), req.birthDate(),
			req.gender(), req.height(), req.weight(),
			req.activityLevel(), req.healthGoal(), req.allergy(), req.contactEmail()
		);
		if (req.name() != null && !req.name().isBlank()) {
			userDao.updateNameById(req.userId(), req.name());
		}
		return userDao.findProfileById(req.userId());
	}
}
