package com.medimeal.backend.domain.auth.dto;

import java.time.Instant;

public record PasswordResetToken(String email, Instant expiresAt) {}
