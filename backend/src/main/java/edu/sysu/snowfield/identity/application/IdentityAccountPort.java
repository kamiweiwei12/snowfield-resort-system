package edu.sysu.snowfield.identity.application;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.Set;

/** 身份用例的数据访问端口；持久化行类型不得泄漏到 application。 */
public interface IdentityAccountPort {

    Optional<Account> findByEmail(String email);

    Optional<Account> findById(long userId);

    Optional<Account> createCustomer(String email, String passwordHash, String displayName, String phone);

    record Account(long userId,
                   String email,
                   String passwordHash,
                   String displayName,
                   String phone,
                   String status,
                   Set<String> roles,
                   OffsetDateTime createdAt) {
    }
}
