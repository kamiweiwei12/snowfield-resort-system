package edu.sysu.snowfield.payment.api;

import java.time.OffsetDateTime;

/** 支付响应中一次性交付的明文核销码，对应 API_CONTRACT VerificationCodeResponse。 */
public record VerificationCodeResponse(
        String tokenId,
        String orderItemId,
        String tokenCode,
        OffsetDateTime validFrom,
        OffsetDateTime validUntil) {
}
