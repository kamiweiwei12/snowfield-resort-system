package edu.sysu.snowfield.identity.api;

import java.time.OffsetDateTime;
import java.util.List;

public record UserResponse(
        String id,
        String email,
        String displayName,
        String phone,
        List<String> roles,
        OffsetDateTime createdAt) {
}
