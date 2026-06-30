package com.medimeal.backend.domain.user.service;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicReference;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import com.medimeal.backend.domain.user.dao.UserDao;
import com.medimeal.backend.domain.user.dto.UserProfileResponse;

class ProfileImageServiceTest {

	@TempDir
	Path uploadDirectory;

	@Test
	void uploadStoresValidatedImageAndUpdatesProfile() throws Exception {
		UserDao userDao = mock(UserDao.class);
		AtomicReference<String> storedUrl = new AtomicReference<>();
		when(userDao.findProfileById(1L)).thenAnswer(ignored -> profile(storedUrl.get()));
		when(userDao.updateProfileImageById(org.mockito.ArgumentMatchers.eq(1L),
			org.mockito.ArgumentMatchers.anyString())).thenAnswer(invocation -> {
			storedUrl.set(invocation.getArgument(1));
			return 1;
		});

		ByteArrayOutputStream output = new ByteArrayOutputStream();
		ImageIO.write(new BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB), "png", output);
		MockMultipartFile image = new MockMultipartFile("image", "profile.png", "image/png", output.toByteArray());
		ProfileImageService service = new ProfileImageService(userDao, uploadDirectory.toString());

		UserProfileResponse result = service.upload(1L, image);

		assertTrue(result.getProfileImageUrl().startsWith("/uploads/profile-images/1-"));
		assertTrue(Files.exists(uploadDirectory.resolve(Path.of(result.getProfileImageUrl()).getFileName())));
	}

	@Test
	void uploadRejectsNonImageFile() {
		UserDao userDao = mock(UserDao.class);
		when(userDao.findProfileById(1L)).thenReturn(profile(null));
		ProfileImageService service = new ProfileImageService(userDao, uploadDirectory.toString());
		MockMultipartFile text = new MockMultipartFile("image", "profile.txt", "text/plain", "not image".getBytes());

		assertThrows(IllegalArgumentException.class, () -> service.upload(1L, text));
	}

	@Test
	void accountDeletionRemovesStoredLocalImage() throws Exception {
		UserDao userDao = mock(UserDao.class);
		Path stored = uploadDirectory.resolve("1-old.png");
		Files.write(stored, new byte[] { 1, 2, 3 });
		when(userDao.findProfileImageUrlById(1L)).thenReturn("/uploads/profile-images/1-old.png");
		ProfileImageService service = new ProfileImageService(userDao, uploadDirectory.toString());

		service.deleteStoredImageForAccount(1L);

		assertFalse(Files.exists(stored));
	}

	private UserProfileResponse profile(String imageUrl) {
		UserProfileResponse profile = new UserProfileResponse();
		profile.setId(1L);
		profile.setName("테스트");
		profile.setProfileImageUrl(imageUrl);
		return profile;
	}
}
