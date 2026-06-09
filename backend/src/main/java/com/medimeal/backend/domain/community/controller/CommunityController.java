package com.medimeal.backend.domain.community.controller;

import java.util.List;
import java.util.Map;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.medimeal.backend.domain.community.dto.CommentCreateRequest;
import com.medimeal.backend.domain.community.dto.CommentResponse;
import com.medimeal.backend.domain.community.dto.PostCreateRequest;
import com.medimeal.backend.domain.community.dto.PostDetail;
import com.medimeal.backend.domain.community.dto.PostListResponse;
import com.medimeal.backend.domain.community.dto.PostUpdateRequest;
import com.medimeal.backend.domain.community.service.PostService;

@RestController
@RequestMapping("/api/posts")
public class CommunityController {

	private final PostService postService;

	public CommunityController(PostService postService) {
		this.postService = postService;
	}

	@GetMapping
	public PostListResponse getPosts(
		@RequestParam(required = false) String category,
		@RequestParam(defaultValue = "1") int page,
		@RequestParam(defaultValue = "10") int size
	) {
		return postService.getPosts(category, page, size);
	}

	@GetMapping("/{postId}")
	public PostDetail getPost(@PathVariable Long postId) {
		return postService.getPost(postId);
	}

	// 작성자는 클라이언트 값이 아니라 검증된 JWT 토큰의 userId(principal)로 식별한다.
	@PostMapping
	public PostDetail createPost(
		@AuthenticationPrincipal Long userId,
		@RequestBody PostCreateRequest request
	) {
		return postService.createPost(userId, request);
	}

	@PutMapping("/{postId}")
	public PostDetail updatePost(
		@AuthenticationPrincipal Long userId,
		@PathVariable Long postId,
		@RequestBody PostUpdateRequest request
	) {
		return postService.updatePost(userId, postId, request);
	}

	@DeleteMapping("/{postId}")
	public Map<String, String> deletePost(
		@AuthenticationPrincipal Long userId,
		Authentication authentication,
		@PathVariable Long postId
	) {
		postService.deletePost(userId, postId, isAdmin(authentication));
		return Map.of("message", "deleted");
	}

	@GetMapping("/{postId}/comments")
	public List<CommentResponse> getComments(@PathVariable Long postId) {
		return postService.getComments(postId);
	}

	@PostMapping("/{postId}/comments")
	public CommentResponse addComment(
		@AuthenticationPrincipal Long userId,
		@PathVariable Long postId,
		@RequestBody CommentCreateRequest request
	) {
		return postService.addComment(userId, postId, request);
	}

	@DeleteMapping("/{postId}/comments/{commentId}")
	public Map<String, String> deleteComment(
		@AuthenticationPrincipal Long userId,
		Authentication authentication,
		@PathVariable Long postId,
		@PathVariable Long commentId
	) {
		postService.deleteComment(userId, commentId, isAdmin(authentication));
		return Map.of("message", "deleted");
	}

	// SecurityContext 의 권한에 ROLE_ADMIN 이 있으면 관리자로 판단한다.
	private boolean isAdmin(Authentication authentication) {
		return authentication != null && authentication.getAuthorities().stream()
			.anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
	}
}
