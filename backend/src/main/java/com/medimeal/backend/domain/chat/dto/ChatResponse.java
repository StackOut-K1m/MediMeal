package com.medimeal.backend.domain.chat.dto;

import java.util.List;

public record ChatResponse(String answer, List<ChatOption> options) {

	public ChatResponse(String answer) {
		this(answer, List.of());
	}
}
