package com.medimeal.backend.domain.user.service;

import org.springframework.stereotype.Service;

import com.medimeal.backend.domain.user.dao.UserDao;
import com.medimeal.backend.domain.user.dao.UserProfilesDao;
import com.medimeal.backend.domain.user.dto.UpdateProfileRequest;
import com.medimeal.backend.domain.user.dto.UserProfileResponse;

import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

	private final UserDao userDao;
	private final UserProfilesDao userProfilesDao;
	private final ProfileImageService profileImageService;

	public UserService(UserDao userDao, UserProfilesDao userProfilesDao, ProfileImageService profileImageService) {
		this.userDao = userDao;
		this.userProfilesDao = userProfilesDao;
		this.profileImageService = profileImageService;
	}

	public UserProfileResponse getProfileById(Long userId) {
		return userDao.findProfileById(userId);
	}

	public UserProfileResponse updateProfile(UpdateProfileRequest req) {
		userProfilesDao.upsert(req.getUserId(), req.getNickname(), req.getPhone(), req.getBirthDate(), req.getGender(),
				req.getHeight(), req.getWeight(), req.getTargetWeight(), req.getActivityLevel(), req.getHealthGoal(),
				req.getAllergy(), req.getContactEmail());
		if (req.getWeight() != null) {
			userProfilesDao.upsertWeightRecord(req.getUserId(), req.getWeight());
		}
		if (req.getName() != null && !req.getName().isBlank()) {
			userDao.updateNameById(req.getUserId(), req.getName());
		}
		return userDao.findProfileById(req.getUserId());
	}

	// 회원탈퇴: "{이름}/탈퇴하겠습니다" 확인 문구가 정확히 일치할 때만 삭제한다.
	// users 삭제 시 프로필·식단·복약·게시글 등은 FK ON DELETE CASCADE 로 함께 삭제된다.
	@Transactional
	public void deleteAccount(Long userId, String confirmation) {
		if (userId == null || userId <= 0) {
			throw new IllegalArgumentException("userId is required.");
		}
		String name = userDao.findNameById(userId);
		if (name == null) {
			throw new IllegalArgumentException("사용자를 찾을 수 없습니다.");
		}
		String expected = name + "/탈퇴하겠습니다";
		if (confirmation == null || !expected.equals(confirmation.trim())) {
			throw new IllegalArgumentException("확인 문구가 일치하지 않습니다. \"" + expected + "\"를 정확히 입력해 주세요.");
		}
		profileImageService.deleteStoredImageForAccount(userId);
		userDao.deleteById(userId);
	}
}
