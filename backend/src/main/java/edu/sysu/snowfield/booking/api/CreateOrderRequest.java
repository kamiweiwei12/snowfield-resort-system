package edu.sysu.snowfield.booking.api;

import java.time.OffsetDateTime;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import tools.jackson.databind.JsonNode;

public record CreateOrderRequest(
        @NotBlank String expectedTotal,
        @NotNull @Valid ContactRequest contact,
        @Size(max = 500) String remark,
        @NotEmpty List<@Valid LodgingSelectionRequest> lodgingSelections,
        List<JsonNode> packageSelections,
        List<JsonNode> skiSelections,
        List<JsonNode> liftSelections,
        List<JsonNode> equipmentSelections) {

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
}
