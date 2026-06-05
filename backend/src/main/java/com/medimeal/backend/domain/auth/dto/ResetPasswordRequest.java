package com.medimeal.backend.domain.auth.dto;

public record ResetPasswordRequest(String token, String newPassword) {}
