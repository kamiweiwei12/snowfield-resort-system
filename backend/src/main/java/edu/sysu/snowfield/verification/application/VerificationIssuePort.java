package edu.sysu.snowfield.verification.application;

import java.time.OffsetDateTime;
import java.util.List;

/** 签发/作废端口：由 booking 编排层在支付成功和取消/退款事务内调用。 */
public interface VerificationIssuePort {

    /**
     * 为订单内所有适用的滑雪/缆车订单项签发令牌。
     *
     * @return 需在首次成功支付响应中一次性返回的明文；重放不签发，返回空列表
     */
    List<IssuedCode> issueForOrder(long orderId);

    /** 调用方已锁定主订单。任一票码已使用即不可整单退款。 */
    boolean hasUsedToken(long orderId);

    /** 取消或退款：把订单内 UNUSED 令牌置为 VOID。 */
    void voidForOrder(long orderId);

    record IssuedCode(long tokenId, long orderItemId, String tokenCode,
                      OffsetDateTime validFrom, OffsetDateTime validUntil) {
    }
}
