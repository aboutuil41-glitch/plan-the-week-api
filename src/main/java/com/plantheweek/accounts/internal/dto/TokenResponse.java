package com.plantheweek.accounts.internal.dto;

/** The access token goes in the "Authorization: Bearer" header of every request. */
public record TokenResponse(String accessToken, long expiresInSeconds, String refreshToken) {
}
