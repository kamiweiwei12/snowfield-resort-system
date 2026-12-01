package edu.sysu.snowfield.identity.application;

/** 密码单向哈希端口；application 不依赖具体 BCrypt 实现。 */
public interface PasswordHashPort {

    String hash(String rawPassword);

    boolean matches(String rawPassword, String passwordHash);
}
