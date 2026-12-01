package edu.sysu.snowfield.verification.application;

import java.time.OffsetDateTime;

/**
 * 核销结果。失败不是异常，而是带 failureCode 的结果，由 Controller 映射为稳定错误码。
 *
 * <p>这样 REJECTED 事件与事务正常提交并保留审计；直接抛异常会回滚同一事务的事件写入。</p>
 */
public record VerificationResult(boolean accepted, boolean replayed,
                                 Long eventId, Long tokenId, Long orderItemId,
                                 String result, String failureCode,
                                 OffsetDateTime verifiedAt, Long liftSlotId,
                                 long operatorId) {

    public static VerificationResult accepted(long eventId, long tokenId, long orderItemId,
                                              OffsetDateTime verifiedAt, Long liftSlotId,
                                              long operatorId, boolean replayed) {
        return new VerificationResult(true, replayed, eventId, tokenId, orderItemId,
                "ACCEPTED", null, verifiedAt, liftSlotId, operatorId);
    }

    public static VerificationResult rejected(long eventId, long tokenId, long orderItemId,
                                              String failureCode, boolean replayed,
                                              long operatorId) {
        return new VerificationResult(false, replayed, eventId, tokenId, orderItemId,
                "REJECTED", failureCode, null, null, operatorId);
    }
}
