package com.medimeal.backend.domain.community.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;

import com.medimeal.backend.domain.community.dao.CommentDao;
import com.medimeal.backend.domain.community.dao.PostDao;
import com.medimeal.backend.domain.community.dto.CommentCreateRequest;
import com.medimeal.backend.domain.community.dto.CommentResponse;
import com.medimeal.backend.domain.community.dto.PostCreateRequest;
import com.medimeal.backend.domain.community.dto.PostDetail;
import com.medimeal.backend.domain.notification.service.NotificationService;

class PostServiceTest {

	@Test
	void createNoticeNotifiesAllUsers() {
		PostDao postDao = mock(PostDao.class);
		CommentDao commentDao = mock(CommentDao.class);
		NotificationService notificationService = mock(NotificationService.class);
		PostService postService = new PostService(postDao, commentDao, notificationService);
		PostCreateRequest request = new PostCreateRequest("NOTICE", "서비스 점검 안내", "점검 내용을 확인해 주세요.");
		PostDetail saved = new PostDetail();
		saved.setId(31L);
		saved.setCategory("NOTICE");
		saved.setTitle("서비스 점검 안내");

		doAnswer(invocation -> {
			invocation.<com.medimeal.backend.domain.community.dto.PostInsert>getArgument(0).setId(31L);
			return null;
		}).when(postDao).insertPost(org.mockito.ArgumentMatchers.any());
		when(postDao.findPostById(31L)).thenReturn(saved);

		PostDetail result = postService.createPost(1L, request, true);

		assertEquals(31L, result.getId());
		verify(notificationService).createNoticeNotifications(31L, "서비스 점검 안내");
	}

	@Test
	void adminReplyNotifiesInquiryOwner() {
		PostDao postDao = mock(PostDao.class);
		CommentDao commentDao = mock(CommentDao.class);
		NotificationService notificationService = mock(NotificationService.class);
		PostService postService = new PostService(postDao, commentDao, notificationService);
		PostDetail inquiry = new PostDetail();
		inquiry.setId(33L);
		inquiry.setUserId(7L);
		inquiry.setCategory("QNA");
		inquiry.setTitle("복약 기록 문의");
		CommentResponse savedComment = new CommentResponse();
		savedComment.setId(41L);
		savedComment.setPostId(33L);

		when(postDao.findPostById(33L)).thenReturn(inquiry);
		doAnswer(invocation -> {
			invocation.<com.medimeal.backend.domain.community.dto.CommentInsert>getArgument(0).setId(41L);
			return null;
		}).when(commentDao).insertComment(org.mockito.ArgumentMatchers.any());
		when(commentDao.findCommentById(41L)).thenReturn(savedComment);

		CommentResponse result = postService.addComment(1L, 33L, new CommentCreateRequest("확인했습니다."), true);

		assertEquals(41L, result.getId());
		verify(notificationService).createInquiryReplyNotification(7L, 41L, 33L, "복약 기록 문의");
	}
}
