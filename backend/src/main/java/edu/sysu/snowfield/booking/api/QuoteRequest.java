package edu.sysu.snowfield.booking.api;

import java.time.OffsetDateTime;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

import tools.jackson.databind.JsonNode;

public record QuoteRequest(
        @NotEmpty List<@Valid LodgingSelection> lodgingSelections,
        List<JsonNode> packageSelections,
        List<JsonNode> skiSelections,
        List<JsonNode> liftSelections,
        List<JsonNode> equipmentSelections) {

    public record LodgingSelection(
            @NotBlank String resourceUnitId,
            @NotBlank @Pattern(regexp = "OVERNIGHT|DAY_PASS") String stayMode,
            @NotNull OffsetDateTime startAt,
            @NotNull OffsetDateTime endAt,
            @Positive int guestCount) {
    }
}
