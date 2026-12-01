package edu.sysu.snowfield.verification.application;

/** 核销命令。tokenCode 为明文，只在内存中参与 SHA-256，绝不落库或写日志。 */
public record VerificationCommand(String tokenCode, Long liftSlotId,
                                  String idempotencyKey, long operatorId) {

    /** 请求指纹基串：不包含操作员ID（已由幂等键作用域覆盖）。 */
    public String fingerprintBase() {
        return "tokenCode=" + tokenCode() + "|liftSlotId=" + liftSlotId();
    }
}
