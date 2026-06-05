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
			req.getUserId(),
			req.getNickname(), req.getPhone(), req.getBirthDate(),
			req.getGender(), req.getHeight(), req.getWeight(),
			req.getActivityLevel(), req.getHealthGoal(), req.getAllergy(), req.getContactEmail()
		);
		if (req.getName() != null && !req.getName().isBlank()) {
			userDao.updateNameById(req.getUserId(), req.getName());
		}
		return userDao.findProfileById(req.getUserId());
	}
}
