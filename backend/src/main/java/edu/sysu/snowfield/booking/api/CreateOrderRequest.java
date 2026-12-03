package edu.sysu.snowfield.booking.api;

import java.time.OffsetDateTime;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import tools.jackson.databind.JsonNode;

public record CreateOrderRequest(
        @NotBlank String expectedTotal,
        @NotNull @Valid ContactRequest contact,
        @Size(max = 500) String remark,
        List<@Valid LodgingSelectionRequest> lodgingSelections,
        List<JsonNode> packageSelections,
        List<@Valid SkiSelectionRequest> skiSelections,
        List<@Valid LiftSelectionRequest> liftSelections,
        List<@Valid EquipmentSelectionRequest> equipmentSelections) {

    public record ContactRequest(
            @NotBlank @Size(max = 64) String name,
            @NotBlank @Size(max = 32) String phone) {
    }

    public record LodgingSelectionRequest(
            @NotBlank String resourceUnitId,
            @NotBlank @Pattern(regexp = "OVERNIGHT|DAY_PASS") String stayMode,
            @NotNull OffsetDateTime startAt,
            @NotNull OffsetDateTime endAt,
            @Positive int guestCount) {
    }

    public record SkiSelectionRequest(
            @NotBlank String skiSessionId,
            @Positive int quantity) {
    }

    public record LiftSelectionRequest(
            @NotBlank String liftSlotId,
            @Positive int quantity) {
    }

    public record EquipmentSelectionRequest(
            @NotBlank String equipmentModelId,
            @NotNull OffsetDateTime startAt,
            @NotNull OffsetDateTime endAt,
            @Positive int quantity) {
    }
}
