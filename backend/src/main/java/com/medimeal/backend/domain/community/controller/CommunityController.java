package com.medimeal.backend.domain.community.controller;

import java.util.List;
import java.util.Map;

import org.springframework.security.core.Authentication;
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
import com.medimeal.backend.domain.auth.service.UserAuthorizationService;

@RestController
@RequestMapping("/api/posts")
public class CommunityController {

	private final PostService postService;
	private final UserAuthorizationService authorizationService;

	public CommunityController(PostService postService, UserAuthorizationService authorizationService) {
		this.postService = postService;
		this.authorizationService = authorizationService;
	}

	@GetMapping
	public PostListResponse getPosts(@RequestParam(required = false) String category,
			@RequestParam(required = false) Long userId, @RequestParam(defaultValue = "1") int page,
			@RequestParam(defaultValue = "10") int size, Authentication authentication) {
		Long effectiveUserId = authorizationService.currentUserId(authentication);
		return postService.getPosts(category, page, size, effectiveUserId, isAdmin(authentication));
	}

	@GetMapping("/{postId}")
	public PostDetail getPost(@PathVariable Long postId, @RequestParam(required = false) Long userId,
			Authentication authentication) {
		return postService.getPost(postId, authorizationService.currentUserId(authentication), isAdmin(authentication));
	}

	@PostMapping
	public PostDetail createPost(@RequestBody PostCreateRequest request, Authentication authentication) {
		Long userId = authorizationService.requireCurrentUser(authentication);
		return postService.createPost(userId, request, isAdmin(authentication));
	}

	@PutMapping("/{postId}")
	public PostDetail updatePost(@PathVariable Long postId, @RequestBody PostUpdateRequest request,
			Authentication authentication) {
		Long userId = authorizationService.requireCurrentUser(authentication);
		return postService.updatePost(userId, postId, request, isAdmin(authentication));
	}

	@DeleteMapping("/{postId}")
	public Map<String, String> deletePost(@RequestParam Long userId, Authentication authentication,
			@PathVariable Long postId) {
		postService.deletePost(authorizationService.requireCurrentUser(authentication), postId, isAdmin(authentication));
		return Map.of("message", "deleted");
	}

	@GetMapping("/{postId}/comments")
	public List<CommentResponse> getComments(@PathVariable Long postId, @RequestParam(required = false) Long userId,
			Authentication authentication) {
		return postService.getComments(postId, authorizationService.currentUserId(authentication), isAdmin(authentication));
	}

	@PostMapping("/{postId}/comments")
	public CommentResponse addComment(@PathVariable Long postId, @RequestBody CommentCreateRequest request,
			Authentication authentication) {
		return postService.addComment(authorizationService.requireCurrentUser(authentication), postId, request,
				isAdmin(authentication));
	}

	@DeleteMapping("/{postId}/comments/{commentId}")
	public Map<String, String> deleteComment(@RequestParam Long userId, Authentication authentication,
			@PathVariable Long postId, @PathVariable Long commentId) {
		postService.deleteComment(authorizationService.requireCurrentUser(authentication), postId, commentId,
				isAdmin(authentication));
		return Map.of("message", "deleted");
	}

	// SecurityContext 의 권한에 ROLE_ADMIN 이 있으면 관리자로 판단한다.
	private boolean isAdmin(Authentication authentication) {
		return authentication != null
				&& authentication.getAuthorities().stream().anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
	}
}
