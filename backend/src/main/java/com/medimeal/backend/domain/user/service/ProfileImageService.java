package com.medimeal.backend.domain.user.service;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.UUID;

import javax.imageio.ImageIO;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.medimeal.backend.domain.user.dao.UserDao;
import com.medimeal.backend.domain.user.dto.UserProfileResponse;

@Service
public class ProfileImageService {

	private static final long MAX_FILE_SIZE = 5L * 1024 * 1024;
	private static final int MAX_DIMENSION = 4096;
	private static final String PUBLIC_PATH = "/uploads/profile-images/";
	private static final Map<String, String> EXTENSIONS = Map.of("image/jpeg", "jpg", "image/png", "png");

	private final UserDao userDao;
	private final Path uploadDirectory;

	public ProfileImageService(UserDao userDao,
			@Value("${medimeal.profile-image-dir:uploads/profile-images}") String uploadDirectory) {
		this.userDao = userDao;
		this.uploadDirectory = Path.of(uploadDirectory).toAbsolutePath().normalize();
	}

	public UserProfileResponse upload(Long userId, MultipartFile image) {
		if (userId == null || userId <= 0) {
			throw new IllegalArgumentException("userId is required.");
		}
		UserProfileResponse current = userDao.findProfileById(userId);
		if (current == null) {
			throw new IllegalArgumentException("사용자를 찾을 수 없습니다.");
		}
		validateImage(image);

		String extension = EXTENSIONS.get(image.getContentType());
		String filename = userId + "-" + UUID.randomUUID() + "." + extension;
		Path destination = uploadDirectory.resolve(filename).normalize();
		if (!destination.getParent().equals(uploadDirectory)) {
			throw new IllegalArgumentException("올바르지 않은 파일 경로입니다.");
		}

		Path temporary = null;
		try {
			Files.createDirectories(uploadDirectory);
			temporary = Files.createTempFile(uploadDirectory, "profile-", ".tmp");
			try (InputStream input = image.getInputStream()) {
				Files.copy(input, temporary, StandardCopyOption.REPLACE_EXISTING);
			}
			moveFile(temporary, destination);
			if (userDao.updateProfileImageById(userId, PUBLIC_PATH + filename) == 0) {
				Files.deleteIfExists(destination);
				throw new IllegalArgumentException("사용자를 찾을 수 없습니다.");
			}
			deletePreviousLocalImage(current.getProfileImageUrl(), destination);
			return userDao.findProfileById(userId);
		} catch (IOException exception) {
			deleteQuietly(temporary);
			deleteQuietly(destination);
			throw new IllegalArgumentException("프로필 이미지를 저장하지 못했습니다.");
		}
	}

	public UserProfileResponse resetToDefault(Long userId) {
		if (userId == null || userId <= 0) {
			throw new IllegalArgumentException("userId is required.");
		}
		UserProfileResponse current = userDao.findProfileById(userId);
		if (current == null) {
			throw new IllegalArgumentException("사용자를 찾을 수 없습니다.");
		}
		if (userDao.updateProfileImageById(userId, null) == 0) {
			throw new IllegalArgumentException("사용자를 찾을 수 없습니다.");
		}
		deletePreviousLocalImage(current.getProfileImageUrl(), null);
		return userDao.findProfileById(userId);
	}

	public void deleteStoredImageForAccount(Long userId) {
		if (userId == null || userId <= 0)
			return;
		deletePreviousLocalImage(userDao.findProfileImageUrlById(userId), null);
	}

	private void validateImage(MultipartFile image) {
		if (image == null || image.isEmpty()) {
			throw new IllegalArgumentException("이미지 파일을 선택해 주세요.");
		}
		if (image.getSize() > MAX_FILE_SIZE) {
			throw new IllegalArgumentException("프로필 이미지는 5MB 이하만 업로드할 수 있습니다.");
		}
		if (!EXTENSIONS.containsKey(image.getContentType())) {
			throw new IllegalArgumentException("JPG 또는 PNG 이미지만 업로드할 수 있습니다.");
		}
		try (InputStream input = image.getInputStream()) {
			BufferedImage decoded = ImageIO.read(input);
			if (decoded == null || decoded.getWidth() <= 0 || decoded.getHeight() <= 0
					|| decoded.getWidth() > MAX_DIMENSION || decoded.getHeight() > MAX_DIMENSION) {
				throw new IllegalArgumentException("올바른 이미지 파일이 아닙니다.");
			}
		} catch (IOException exception) {
			throw new IllegalArgumentException("이미지 파일을 확인하지 못했습니다.");
		}
	}

	private void moveFile(Path source, Path destination) throws IOException {
		try {
			Files.move(source, destination, StandardCopyOption.ATOMIC_MOVE);
		} catch (AtomicMoveNotSupportedException exception) {
			Files.move(source, destination, StandardCopyOption.REPLACE_EXISTING);
		}
	}

	private void deletePreviousLocalImage(String previousUrl, Path newImage) {
		if (previousUrl == null || !previousUrl.startsWith(PUBLIC_PATH))
			return;
		String filename = Path.of(previousUrl.substring(PUBLIC_PATH.length())).getFileName().toString();
		Path previous = uploadDirectory.resolve(filename).normalize();
		if (previous.getParent().equals(uploadDirectory) && (newImage == null || !previous.equals(newImage))) {
			deleteQuietly(previous);
		}
	}

	private void deleteQuietly(Path path) {
		if (path == null)
			return;
		try {
			Files.deleteIfExists(path);
		} catch (IOException ignored) {
			// 새 이미지 저장 성공 여부를 이전 파일 정리 실패로 되돌리지 않는다.
		}
	}
}
