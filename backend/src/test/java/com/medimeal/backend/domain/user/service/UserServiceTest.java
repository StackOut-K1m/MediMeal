package com.medimeal.backend.domain.user.service;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;

import com.medimeal.backend.domain.user.dao.UserDao;
import com.medimeal.backend.domain.user.dao.UserProfilesDao;

class UserServiceTest {

	@Test
	void deleteAccountRemovesProfileImageBeforeUserRow() {
		UserDao userDao = mock(UserDao.class);
		UserProfilesDao userProfilesDao = mock(UserProfilesDao.class);
		ProfileImageService profileImageService = mock(ProfileImageService.class);
		when(userDao.findNameById(1L)).thenReturn("테스트");
		UserService service = new UserService(userDao, userProfilesDao, profileImageService);

		service.deleteAccount(1L, "테스트/탈퇴하겠습니다");

		verify(profileImageService).deleteStoredImageForAccount(1L);
		verify(userDao).deleteById(1L);
	}
}
