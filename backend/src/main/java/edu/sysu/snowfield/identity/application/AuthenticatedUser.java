package edu.sysu.snowfield.identity.application;

import java.time.OffsetDateTime;
import java.util.Set;

/** 登录或注册成功后的应用层结果。 */
public record AuthenticatedUser(
        String accessToken,
        OffsetDateTime expiresAt,
        UserSummary user) {

    public record UserSummary(long userId,
                              String email,
                              String displayName,
                              String phone,
                              Set<String> roles,
                              OffsetDateTime createdAt) {
    }
}
