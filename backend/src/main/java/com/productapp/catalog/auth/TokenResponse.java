package com.productapp.catalog.auth;

public record TokenResponse(String token, long expiresInSeconds) {
}
