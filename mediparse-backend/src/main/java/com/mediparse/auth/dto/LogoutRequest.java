package com.mediparse.auth.dto;

public record LogoutRequest(
        String refreshToken
) {
}
