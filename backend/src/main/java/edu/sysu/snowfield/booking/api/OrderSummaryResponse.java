package edu.sysu.snowfield.booking.api;

import java.time.OffsetDateTime;

public record OrderSummaryResponse(
        String id,
        String orderNo,
        String status,
        String currency,
        String totalAmount,
        OffsetDateTime expiresAt,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt) {
}
