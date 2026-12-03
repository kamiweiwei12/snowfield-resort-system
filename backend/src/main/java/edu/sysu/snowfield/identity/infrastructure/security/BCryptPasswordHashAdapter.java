package edu.sysu.snowfield.identity.infrastructure.security;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import edu.sysu.snowfield.identity.application.PasswordHashPort;

/** 使用全局 BCrypt(12) PasswordEncoder 的单向哈希适配器。 */
@Component
public class BCryptPasswordHashAdapter implements PasswordHashPort {

    private final PasswordEncoder encoder;

    public BCryptPasswordHashAdapter(PasswordEncoder encoder) {
        this.encoder = encoder;
    }

    @Override
    public String hash(String rawPassword) {
        return encoder.encode(rawPassword);
    }

    @Override
    public boolean matches(String rawPassword, String passwordHash) {
        return encoder.matches(rawPassword, passwordHash);
    }
}
