package edu.sysu.snowfield.identity.application;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.regex.Pattern;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import edu.sysu.snowfield.common.web.BusinessException;
import edu.sysu.snowfield.common.web.ErrorCode;
import edu.sysu.snowfield.identity.application.AuthenticatedUser.UserSummary;
import edu.sysu.snowfield.identity.application.IdentityAccountPort.Account;

/** 注册、登录与当前用户查询的统一身份用例。 */
@Service
public class IdentityApplicationService {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

    private final IdentityAccountPort accounts;
    private final PasswordHashPort passwords;
    private final AccessTokenPort accessTokens;

    public IdentityApplicationService(IdentityAccountPort accounts,
                                      PasswordHashPort passwords,
                                      AccessTokenPort accessTokens) {
        this.accounts = accounts;
        this.passwords = passwords;
        this.accessTokens = accessTokens;
    }

    @Transactional
    public AuthenticatedUser register(RegisterCommand command) {
        String email = normalizeEmail(command.email());
        validateRegistrationEmail(email);
        String displayName = command.displayName() == null ? "" : command.displayName().trim();
        String phone = normalizeOptional(command.phone());
        validatePassword(command.password());
        if (displayName.isEmpty() || displayName.codePointCount(0, displayName.length()) > 64) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "显示名称长度必须为1至64个字符");
        }

        Account account = accounts.createCustomer(
                        email, passwords.hash(command.password()), displayName, phone)
                .orElseThrow(() -> new BusinessException(ErrorCode.EMAIL_ALREADY_REGISTERED));
        return authenticate(account);
    }

    @Transactional(readOnly = true)
    public AuthenticatedUser login(LoginCommand command) {
        String email = normalizeEmail(command.email());
        Account account = accounts.findByEmail(email).orElse(null);
        if (account == null || command.password() == null || !"ACTIVE".equals(account.status())
                || !passwords.matches(command.password(), account.passwordHash())) {
            throw new BusinessException(ErrorCode.INVALID_CREDENTIALS);
        }
        return authenticate(account);
    }

    @Transactional(readOnly = true)
    public UserSummary currentUser(long userId) {
        Account account = accounts.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ACCESS_DENIED));
        if (!"ACTIVE".equals(account.status())) {
            throw new BusinessException(ErrorCode.ACCESS_DENIED);
        }
        return summary(account);
    }

    private AuthenticatedUser authenticate(Account account) {
        AccessTokenPort.IssuedAccessToken token = accessTokens.issue(account.userId(), account.roles());
        return new AuthenticatedUser(token.accessToken(), token.expiresAt(), summary(account));
    }

    private static UserSummary summary(Account account) {
        return new UserSummary(account.userId(), account.email(), account.displayName(), account.phone(),
                account.roles(), account.createdAt());
    }

    private static String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    private static void validateRegistrationEmail(String email) {
        if (email.length() > 254 || !EMAIL_PATTERN.matcher(email).matches()) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "邮箱格式无效");
        }
    }

    private static String normalizeOptional(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private static void validatePassword(String password) {
        if (password == null) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "密码不能为空");
        }
        int codePoints = password.codePointCount(0, password.length());
        int utf8Bytes = password.getBytes(StandardCharsets.UTF_8).length;
        if (codePoints < 8 || codePoints > 64 || utf8Bytes > 72) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED,
                    "密码须为8至64个字符且UTF-8编码不超过72字节");
        }
    }

    public record RegisterCommand(String email, String password, String displayName, String phone) {
    }

    public record LoginCommand(String email, String password) {
    }
}
