package edu.sysu.snowfield.verification.api;

import java.time.OffsetDateTime;

/** 核销成功响应 DTO，对应 API_CONTRACT VerificationResponse。 */
public record VerificationResponse(
        String verificationEventId,
        String tokenId,
        String orderItemId,
        String status,
        String result,
        OffsetDateTime verifiedAt,
        String liftSlotId,
        String operatorId) {
}
