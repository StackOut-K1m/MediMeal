package com.medimeal.backend.global.exception;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

	@ExceptionHandler(IllegalArgumentException.class)
	public ResponseEntity<Map<String, Object>> handleIllegalArgument(IllegalArgumentException exception) {
		return ResponseEntity.badRequest()
				.body(Map.of("status", HttpStatus.BAD_REQUEST.value(), "error",
						HttpStatus.BAD_REQUEST.getReasonPhrase(), "message",
						exception.getMessage() == null ? "잘못된 요청입니다." : exception.getMessage()));
	}
}
