package edu.sysu.snowfield.identity.api;

import java.time.OffsetDateTime;

public record AuthResponse(
        String accessToken,
        String tokenType,
        OffsetDateTime expiresAt,
        UserResponse user) {
}
