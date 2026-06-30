package com.medimeal.backend.domain.notification.dao;

import java.time.LocalDate;
import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.medimeal.backend.domain.notification.dto.NotificationItem;
import com.medimeal.backend.domain.notification.dto.NotificationSettingsRow;

@Mapper
public interface NotificationDao {

	void insertReminder(@Param("userId") Long userId, @Param("type") String type, @Param("sourceId") Long sourceId,
			@Param("scheduleDate") LocalDate scheduleDate, @Param("scheduleSlot") String scheduleSlot,
			@Param("title") String title, @Param("message") String message, @Param("targetUrl") String targetUrl);

	void insertNoticeForAllUsers(@Param("postId") Long postId, @Param("scheduleDate") LocalDate scheduleDate,
			@Param("message") String message, @Param("targetUrl") String targetUrl);

	List<NotificationItem> findNotifications(@Param("userId") Long userId, @Param("limit") int limit);

	long countUnread(@Param("userId") Long userId);

	int markRead(@Param("userId") Long userId, @Param("notificationId") Long notificationId);

	int markAllRead(@Param("userId") Long userId);

	void ensureSettings(@Param("userId") Long userId);

	NotificationSettingsRow findSettings(@Param("userId") Long userId);

	int updateSettings(@Param("userId") Long userId, @Param("morningTime") java.time.LocalTime morningTime,
			@Param("lunchTime") java.time.LocalTime lunchTime, @Param("snackTime") java.time.LocalTime snackTime,
			@Param("dinnerTime") java.time.LocalTime dinnerTime, @Param("bedtimeTime") java.time.LocalTime bedtimeTime,
			@Param("retentionDays") int retentionDays);

	int deleteOlderThan(@Param("userId") Long userId, @Param("cutoffDate") LocalDate cutoffDate);

	int deleteRead(@Param("userId") Long userId);
}
