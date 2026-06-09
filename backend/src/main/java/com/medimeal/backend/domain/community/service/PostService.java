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

@Service
public class PostService {

	private static final Set<String> CATEGORIES = Set.of("DIET", "QUESTION", "REVIEW", "INFO", "CHAT", "FEEDBACK");
	private static final int DEFAULT_PAGE = 1;
	private static final int DEFAULT_SIZE = 10;
	private static final int MAX_SIZE = 50;
	private static final int MAX_TITLE = 200;
	private static final int MAX_CONTENT = 10000;
	private static final int MAX_COMMENT = 1000;

	private final PostDao postDao;
	private final CommentDao commentDao;

	public PostService(PostDao postDao, CommentDao commentDao) {
		this.postDao = postDao;
		this.commentDao = commentDao;
	}

	public PostListResponse getPosts(String category, int page, int size) {
		String normalizedCategory = normalizeCategory(category);
		int normalizedPage = normalizePage(page);
		int normalizedSize = normalizeSize(size);
		int offset = (normalizedPage - 1) * normalizedSize;

		List<PostSummary> items = postDao.findPosts(normalizedCategory, offset, normalizedSize);
		long totalCount = postDao.countPosts(normalizedCategory);
		int totalPages = (int) Math.ceil((double) totalCount / normalizedSize);

		return new PostListResponse(items, normalizedPage, normalizedSize, totalCount, totalPages);
	}

	@Transactional
	public PostDetail getPost(Long postId) {
		requireId(postId, "postId");
		postDao.increaseViewCount(postId);
		return findPostOrThrow(postId);
	}

	@Transactional
	public PostDetail createPost(Long userId, PostCreateRequest request) {
		requireUserId(userId);
		String category = requireCategory(request.getCategory());
		String title = requireText(request.getTitle(), "title", MAX_TITLE);
		String content = requireText(request.getContent(), "content", MAX_CONTENT);

		PostInsert insert = new PostInsert(userId, category, title, content);
		postDao.insertPost(insert);
		return findPostOrThrow(insert.getId());
	}

	@Transactional
	public PostDetail updatePost(Long userId, Long postId, PostUpdateRequest request) {
		requireUserId(userId);
		requireId(postId, "postId");
		PostDetail post = findPostOrThrow(postId);
		requireOwner(post.getUserId(), userId);

		String category = requireCategory(request.getCategory());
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
		requireOwnerOrAdmin(post.getUserId(), userId, isAdmin);
		postDao.deletePost(postId);
	}

	public List<CommentResponse> getComments(Long postId) {
		requireId(postId, "postId");
		findPostOrThrow(postId);
		return commentDao.findCommentsByPostId(postId);
	}

	@Transactional
	public CommentResponse addComment(Long userId, Long postId, CommentCreateRequest request) {
		requireUserId(userId);
		requireId(postId, "postId");
		findPostOrThrow(postId);
		String content = requireText(request.getContent(), "content", MAX_COMMENT);

		CommentInsert insert = new CommentInsert(postId, userId, content);
		commentDao.insertComment(insert);
		return commentDao.findCommentById(insert.getId());
	}

	@Transactional
	public void deleteComment(Long userId, Long commentId, boolean isAdmin) {
		requireUserId(userId);
		requireId(commentId, "commentId");
		Long authorId = commentDao.findCommentAuthorId(commentId);
		if (authorId == null) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "댓글을 찾을 수 없습니다.");
		}
		requireOwnerOrAdmin(authorId, userId, isAdmin);
		commentDao.deleteComment(commentId);
	}

	private PostDetail findPostOrThrow(Long postId) {
		PostDetail post = postDao.findPostById(postId);
		if (post == null) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "게시글을 찾을 수 없습니다.");
		}
		return post;
	}

	private void requireOwner(Long ownerId, Long userId) {
		if (ownerId == null || !ownerId.equals(userId)) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "권한이 없습니다.");
		}
	}

	// 관리자(ADMIN)는 본인 글이 아니어도 삭제할 수 있다.
	private void requireOwnerOrAdmin(Long ownerId, Long userId, boolean isAdmin) {
		if (isAdmin) {
			return;
		}
		requireOwner(ownerId, userId);
	}

	private String normalizeCategory(String category) {
		if (category == null || category.isBlank()) {
			return null;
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
