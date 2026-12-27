package edu.sysu.snowfield.verification.application;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

/** 核销读写端口：令牌锁定、事件读取与写入，由 application 服务在单事务内编排。 */
public interface VerificationWritePort {

    /** 按摘要定位令牌并锁定行；返回空表示明文无法匹配任何令牌。 */
    Optional<VerificationToken> findTokenByHashForUpdate(String tokenHash);

    /** 相同操作员+幂等键的事件，用于同键重放。 */
    Optional<VerificationEvent> findEvent(long operatorId, String idempotencyKey);

    /** 插入核销事件并返回事件ID；ACCEPTED 受部分唯一索引兜底。 */
    long insertEvent(NewVerificationEvent event);

    /** 把令牌状态从 UNUSED 更新为目标状态，要求行锁已持有。 */
    int markToken(long tokenId, String fromStatus, String toStatus);

    /** 列出订单中可签发的订单项（滑雪/缆车）及其有效窗口。 */
    List<IssuableItem> findIssuableItems(long orderId);

    /** 订单项是否已签发过令牌（签发幂等保护）。 */
    boolean hasTokensForItem(long orderItemId);

    /** 插入一条令牌摘要。 */
    long insertToken(NewVerificationToken token);

    /** 把订单中 UNUSED 令牌置为 VOID。 */
    int voidUnusedForOrder(long orderId);

    long usedCount(long itemId);

    boolean hasUsedToken(long orderId);

    record VerificationToken(long tokenId, long orderItemId, String status,
                             String itemType, Long liftSlotId,
                             OffsetDateTime validFrom, OffsetDateTime validUntil) {
    }

    record VerificationEvent(long eventId, long tokenId, long orderItemId, String result,
                             String failureCode, String requestFingerprint,
                             OffsetDateTime verifiedAt, Long liftSlotId) {
    }

    record NewVerificationEvent(long tokenId, Long liftSlotId, String result,
                                long operatorId, String idempotencyKey,
                                String requestFingerprint, String failureCode) {
    }

    record IssuableItem(long orderItemId, String itemType, int quantity,
                        OffsetDateTime validFrom, OffsetDateTime validUntil) {
    }

    record NewVerificationToken(long orderItemId, String tokenHash,
                                OffsetDateTime validFrom, OffsetDateTime validUntil) {
    }
}
