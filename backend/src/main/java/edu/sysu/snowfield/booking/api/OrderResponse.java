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
        List<edu.sysu.snowfield.order.application.OrderQueryPort.PurchasedPackage> packages,
        List<OrderItemResponse> items,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt) {

    public record ContactResponse(String name, String phone) {
    }

    public record OrderItemResponse(
            String id,
            String orderPackageId,
            String itemType,
            String itemName,
            String status,
            int quantity,
            String unitPrice,
            String subtotal,
            JsonNode priceExplanation,
            LodgingResponse lodging,
            SkiResponse ski,
            LiftResponse lift,
            EquipmentResponse equipment) {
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

    /** D-029：装备订单项的只读投影，来源 equipment_rental + equipment_model。 */
    public record EquipmentResponse(
            String modelId,
            String modelCode,
            String modelName,
            String trackingMode,
            RentalPeriodResponse rentalPeriod,
            String rentalStatus,
            int quantity,
            String depositAmount,
            List<String> assetCodes,
            OffsetDateTime pickedUpAt,
            OffsetDateTime overdueAt,
            OffsetDateTime returnedAt) {
    }

    public record RentalPeriodResponse(OffsetDateTime startAt, OffsetDateTime endAt) {
    }
}
