package com.medimeal.backend.domain.auth.dto;

public record SignupRequest(String name, String email, String password) {
}
