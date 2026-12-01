package edu.sysu.snowfield.payment.api;

import java.time.OffsetDateTime;
import java.util.List;

/** 首次成功支付携带一次性明文核销码；幂等重放为空数组。 */
public record PaymentResponse(
        String id,
        String paymentNo,
        String orderId,
        String status,
        String amount,
        String method,
        OffsetDateTime paidAt,
        List<VerificationCodeResponse> verificationCodes) {
}
