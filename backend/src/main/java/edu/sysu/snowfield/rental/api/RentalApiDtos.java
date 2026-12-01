package edu.sysu.snowfield.rental.api;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** 装备 API 的请求/响应 DTO 集合，对应 API_CONTRACT。 */
public final class RentalApiDtos {

    private RentalApiDtos() {
    }

    public record PickupRequest() {
    }

    public record ReturnRequest(DamageRequest damage) {
    }

    public record DamageRequest(
            @NotBlank @Size(max = 500) String description,
            @DecimalMin("0.00") BigDecimal cost) {
    }

    public record MaintenanceRequest(
            @NotNull OffsetDateTime startAt,
            @NotNull OffsetDateTime endAt,
            @NotBlank @Size(max = 500) String description,
            @DecimalMin("0.00") BigDecimal cost) {
    }

    public record MaintenanceResponse(String maintenanceId, String assetId, String status) {
    }

    public record EquipmentRentalResponse(
            String id, String orderItemId, String modelId, String modelName,
            String trackingMode, Period rentalPeriod, int quantity, String status,
            OffsetDateTime pickedUpAt, OffsetDateTime overdueAt, OffsetDateTime returnedAt,
            List<String> assets) {

        public record Period(OffsetDateTime startAt, OffsetDateTime endAt) {
        }
    }

    public record EquipmentModelResponse(
            String id, String campgroundId, String code, String name, String trackingMode,
            String rentalPrice, String depositAmount, String currency,
            int availableQuantity, String status) {
    }
}
