package com.medimeal.backend.domain.user.dto;

// 회원탈퇴 요청. confirmation 에는 "{이름}/탈퇴하겠습니다" 문구를 정확히 입력받아 검증한다.
public record DeleteAccountRequest(Long userId, String confirmation) {
}
