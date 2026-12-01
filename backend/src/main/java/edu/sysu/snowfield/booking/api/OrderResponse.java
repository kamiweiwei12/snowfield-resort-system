package edu.sysu.snowfield.booking.api;

import java.time.OffsetDateTime;
import java.util.List;

import tools.jackson.databind.JsonNode;

public record OrderResponse(
        String id,
        String orderNo,
        String status,
        String currency,
        String totalAmount,
        OffsetDateTime expiresAt,
        ContactResponse contact,
        String remark,
        List<Object> packages,
        List<OrderItemResponse> items,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt) {

    public record ContactResponse(String name, String phone) {
    }

    public record OrderItemResponse(
            String id,
            String itemType,
            String itemName,
            String status,
            int quantity,
            String unitPrice,
            String subtotal,
            JsonNode priceExplanation,
            LodgingResponse lodging,
            SkiResponse ski,
            LiftResponse lift) {
    }

    public record LodgingResponse(
            String resourceUnitId,
            String stayMode,
            OffsetDateTime startAt,
            OffsetDateTime endAt,
            int guestCount,
            String occupancyStatus) {
    }

    public record SkiResponse(String skiSessionId, OffsetDateTime startAt, OffsetDateTime endAt) {
    }

    public record LiftResponse(String liftSlotId, OffsetDateTime startAt, OffsetDateTime endAt) {
    }
}
