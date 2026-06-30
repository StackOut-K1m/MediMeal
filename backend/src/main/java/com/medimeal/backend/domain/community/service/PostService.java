package com.medimeal.backend.domain.community.service;

import java.util.List;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.medimeal.backend.domain.community.dao.CommentDao;
import com.medimeal.backend.domain.community.dao.PostDao;
import com.medimeal.backend.domain.community.dto.CommentCreateRequest;
import com.medimeal.backend.domain.community.dto.CommentInsert;
import com.medimeal.backend.domain.community.dto.CommentResponse;
import com.medimeal.backend.domain.community.dto.PostCreateRequest;
import com.medimeal.backend.domain.community.dto.PostDetail;
import com.medimeal.backend.domain.community.dto.PostInsert;
import com.medimeal.backend.domain.community.dto.PostListResponse;
import com.medimeal.backend.domain.community.dto.PostSummary;
import com.medimeal.backend.domain.community.dto.PostUpdateRequest;
import com.medimeal.backend.domain.notification.service.NotificationService;

@Service
public class PostService {

	private static final String NOTICE = "NOTICE";
	private static final String QNA = "QNA";
	private static final Set<String> CATEGORIES = Set.of(NOTICE, QNA);
	private static final int DEFAULT_PAGE = 1;
	private static final int DEFAULT_SIZE = 10;
	private static final int MAX_SIZE = 50;
	private static final int MAX_TITLE = 200;
	private static final int MAX_CONTENT = 10000;
	private static final int MAX_COMMENT = 1000;

	private final PostDao postDao;
	private final CommentDao commentDao;
	private final NotificationService notificationService;

	public PostService(PostDao postDao, CommentDao commentDao, NotificationService notificationService) {
		this.postDao = postDao;
		this.commentDao = commentDao;
		this.notificationService = notificationService;
	}

	public PostListResponse getPosts(String category, int page, int size, Long userId, boolean isAdmin) {
		String normalizedCategory = normalizeCategory(category);
		int normalizedPage = normalizePage(page);
		int normalizedSize = normalizeSize(size);
		int offset = (normalizedPage - 1) * normalizedSize;

		if (QNA.equals(normalizedCategory) && !isAdmin) {
			requireUserId(userId);
		}

		List<PostSummary> items = postDao.findPosts(normalizedCategory, userId, isAdmin, offset, normalizedSize);
		long totalCount = postDao.countPosts(normalizedCategory, userId, isAdmin);
		int totalPages = (int) Math.ceil((double) totalCount / normalizedSize);

		return new PostListResponse(items, normalizedPage, normalizedSize, totalCount, totalPages);
	}

	@Transactional
	public PostDetail getPost(Long postId, Long userId, boolean isAdmin) {
		requireId(postId, "postId");
		PostDetail post = findPostOrThrow(postId);
		validatePostAccess(post, userId, isAdmin);
		postDao.increaseViewCount(postId);
		return findPostOrThrow(postId);
	}

	@Transactional
	public PostDetail createPost(Long userId, PostCreateRequest request, boolean isAdmin) {
		requireUserId(userId);
		String category = requireCategory(request.getCategory());
		validateCreatePermission(category, isAdmin);
		String title = requireText(request.getTitle(), "title", MAX_TITLE);
		String content = requireText(request.getContent(), "content", MAX_CONTENT);

		PostInsert insert = new PostInsert(userId, category, title, content);
		postDao.insertPost(insert);
		if (NOTICE.equals(category)) {
			notificationService.createNoticeNotifications(insert.getId(), title);
		}
		return findPostOrThrow(insert.getId());
	}

	@Transactional
	public PostDetail updatePost(Long userId, Long postId, PostUpdateRequest request, boolean isAdmin) {
		requireUserId(userId);
		requireId(postId, "postId");
		PostDetail post = findPostOrThrow(postId);
		validateEditPermission(post, userId, isAdmin);

		String category = requireCategory(request.getCategory());
		validateCategoryChange(post.getCategory(), category);
		validateCreatePermission(category, isAdmin);
		String title = requireText(request.getTitle(), "title", MAX_TITLE);
		String content = requireText(request.getContent(), "content", MAX_CONTENT);

		postDao.updatePost(postId, category, title, content);
		return findPostOrThrow(postId);
	}

	@Transactional
	public void deletePost(Long userId, Long postId, boolean isAdmin) {
		requireUserId(userId);
		requireId(postId, "postId");
		PostDetail post = findPostOrThrow(postId);
		validateDeletePermission(post, userId, isAdmin);
		postDao.deletePost(postId);
	}

	public List<CommentResponse> getComments(Long postId, Long userId, boolean isAdmin) {
		requireId(postId, "postId");
		PostDetail post = findPostOrThrow(postId);
		validatePostAccess(post, userId, isAdmin);
		if (NOTICE.equals(post.getCategory())) {
			return List.of();
		}
		return commentDao.findCommentsByPostId(postId);
	}

	@Transactional
	public CommentResponse addComment(Long userId, Long postId, CommentCreateRequest request, boolean isAdmin) {
		requireUserId(userId);
		requireId(postId, "postId");
		PostDetail post = findPostOrThrow(postId);
		validateCommentWritePermission(post, userId, isAdmin);
		String content = requireText(request.getContent(), "content", MAX_COMMENT);

		CommentInsert insert = new CommentInsert(postId, userId, content);
		commentDao.insertComment(insert);
		if (QNA.equals(post.getCategory()) && isAdmin) {
			notificationService.createInquiryReplyNotification(post.getUserId(), insert.getId(), postId,
				post.getTitle());
		}
		return commentDao.findCommentById(insert.getId());
	}

	@Transactional
	public void deleteComment(Long userId, Long postId, Long commentId, boolean isAdmin) {
		requireUserId(userId);
		requireId(postId, "postId");
		requireId(commentId, "commentId");
		CommentResponse comment = commentDao.findCommentById(commentId);
		if (comment == null) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "댓글을 찾을 수 없습니다.");
		}
		if (!postId.equals(comment.getPostId())) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "postId does not match comment.");
		}
		PostDetail post = findPostOrThrow(postId);
		validatePostAccess(post, userId, isAdmin);
		requireOwnerOrAdmin(comment.getUserId(), userId, isAdmin);
		commentDao.deleteComment(commentId);
	}

	private PostDetail findPostOrThrow(Long postId) {
		PostDetail post = postDao.findPostById(postId);
		if (post == null) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "게시글을 찾을 수 없습니다.");
		}
		if (!CATEGORIES.contains(post.getCategory())) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "게시글을 찾을 수 없습니다.");
		}
		return post;
	}

	private void requireOwner(Long ownerId, Long userId) {
		if (ownerId == null || !ownerId.equals(userId)) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "권한이 없습니다.");
		}
	}

	private void requireOwnerOrAdmin(Long ownerId, Long userId, boolean isAdmin) {
		if (isAdmin) {
			return;
		}
		requireOwner(ownerId, userId);
	}

	private void validateCreatePermission(String category, boolean isAdmin) {
		if (NOTICE.equals(category) && !isAdmin) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "공지사항은 관리자만 작성할 수 있습니다.");
		}
	}

	private void validateEditPermission(PostDetail post, Long userId, boolean isAdmin) {
		if (NOTICE.equals(post.getCategory())) {
			if (!isAdmin) {
				throw new ResponseStatusException(HttpStatus.FORBIDDEN, "공지사항은 관리자만 수정할 수 있습니다.");
			}
			return;
		}
		requireOwnerOrAdmin(post.getUserId(), userId, isAdmin);
	}

	private void validateDeletePermission(PostDetail post, Long userId, boolean isAdmin) {
		if (NOTICE.equals(post.getCategory())) {
			if (!isAdmin) {
				throw new ResponseStatusException(HttpStatus.FORBIDDEN, "공지사항은 관리자만 삭제할 수 있습니다.");
			}
			return;
		}
		requireOwnerOrAdmin(post.getUserId(), userId, isAdmin);
	}

	private void validatePostAccess(PostDetail post, Long userId, boolean isAdmin) {
		if (NOTICE.equals(post.getCategory())) {
			return;
		}
		if (QNA.equals(post.getCategory())) {
			if (isAdmin) {
				return;
			}
			requireUserId(userId);
			requireOwner(post.getUserId(), userId);
			return;
		}
		throw new ResponseStatusException(HttpStatus.FORBIDDEN, "접근할 수 없는 게시글입니다.");
	}

	private void validateCommentWritePermission(PostDetail post, Long userId, boolean isAdmin) {
		if (NOTICE.equals(post.getCategory())) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "공지사항에는 댓글을 작성할 수 없습니다.");
		}
		if (isAdmin) {
			return;
		}
		requireOwner(post.getUserId(), userId);
	}

	private void validateCategoryChange(String currentCategory, String nextCategory) {
		if (!currentCategory.equals(nextCategory)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "category cannot be changed.");
		}
	}

	private String normalizeCategory(String category) {
		if (category == null || category.isBlank()) {
			return NOTICE;
		}
		String trimmed = category.trim();
		if (!CATEGORIES.contains(trimmed)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "유효하지 않은 카테고리입니다.");
		}
		return trimmed;
	}

	private String requireCategory(String category) {
		if (category == null || category.isBlank()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "category is required.");
		}
		String trimmed = category.trim();
		if (!CATEGORIES.contains(trimmed)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "유효하지 않은 카테고리입니다.");
		}
		return trimmed;
	}

	private void requireUserId(Long userId) {
		if (userId == null || userId <= 0) {
			throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
		}
	}

	private void requireId(Long value, String name) {
		if (value == null || value <= 0) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, name + " is required.");
		}
	}

	private String requireText(String value, String name, int max) {
		if (value == null || value.isBlank()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, name + " is required.");
		}
		String trimmed = value.trim();
		if (trimmed.length() > max) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, name + " is too long.");
		}
		return trimmed;
	}

	private int normalizePage(int page) {
		return page > 0 ? page : DEFAULT_PAGE;
	}

	private int normalizeSize(int size) {
		if (size <= 0) {
			return DEFAULT_SIZE;
		}
		return Math.min(size, MAX_SIZE);
	}
}
