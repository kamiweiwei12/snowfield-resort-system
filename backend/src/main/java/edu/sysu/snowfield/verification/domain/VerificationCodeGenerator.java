package edu.sysu.snowfield.verification.domain;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.HexFormat;

/**
 * 文本核销码生成器：明文只在签发时产生，数据库只保存 SHA-256 摘要。
 *
 * <p>纯领域类，不依赖 Spring / MyBatis / HTTP / 数据库（架构规则 R9）。明文使用
 * Crockford Base32 以避免 O/0、I/1 混淆；摘要固定为64位小写十六进制，与 V7
 * {@code ck_verification_token_hash} 一致。</p>
 */
public final class VerificationCodeGenerator {

    private static final char[] ALPHABET = "0123456789ABCDEFGHJKMNPQRSTVWXYZ".toCharArray();
    private static final SecureRandom RANDOM = new SecureRandom();

    private VerificationCodeGenerator() {
    }

    /** 生成带前缀的明文核销码，例如 {@code SF-3JQ7K2M9...}。 */
    public static String generatePlainCode() {
        byte[] raw = new byte[16];
        RANDOM.nextBytes(raw);
        StringBuilder code = new StringBuilder("SF-");
        int bufferedBits = 0;
        int buffer = 0;
        for (byte value : raw) {
            buffer = (buffer << 8) | (value & 0xFF);
            bufferedBits += 8;
            while (bufferedBits >= 5) {
                bufferedBits -= 5;
                code.append(ALPHABET[(buffer >>> bufferedBits) & 0x1F]);
            }
        }
        if (bufferedBits > 0) {
            code.append(ALPHABET[(buffer << (5 - bufferedBits)) & 0x1F]);
        }
        return code.toString();
    }

    /** 计算小写 SHA-256 十六进制摘要；明文码与请求指纹共用同一实现。 */
    public static String sha256Hex(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 算法不可用", ex);
        }
    }
}
