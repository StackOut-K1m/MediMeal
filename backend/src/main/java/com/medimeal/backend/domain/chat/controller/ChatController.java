package com.medimeal.backend.domain.chat.controller;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.core.Authentication;

import com.medimeal.backend.domain.chat.dto.ChatRequest;
import com.medimeal.backend.domain.chat.dto.ChatResponse;
import com.medimeal.backend.domain.chat.service.ChatService;
import com.medimeal.backend.domain.auth.service.UserAuthorizationService;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

	private final ChatService chatService;
	private final UserAuthorizationService authorizationService;

	public ChatController(ChatService chatService, UserAuthorizationService authorizationService) {
		this.chatService = chatService;
		this.authorizationService = authorizationService;
	}

	@PostMapping
	public ChatResponse chat(@RequestBody ChatRequest request, Authentication authentication) {
		authorizationService.requireSameUser(authentication, request.userId());
		return chatService.answer(request);
	}
}
