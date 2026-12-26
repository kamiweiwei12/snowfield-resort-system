package edu.sysu.snowfield.booking.api;

import java.time.OffsetDateTime;
import edu.sysu.snowfield.booking.api.CreateOrderRequest.*;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

import jakarta.validation.constraints.Size;

public record QuoteRequest(
        @NotNull List<@NotNull @Valid LodgingSelection> lodgingSelections,
        @Size(max = 20) List<@NotNull @Valid PackageSelection> packageSelections,
        List<@NotNull @Valid SkiSelectionRequest> skiSelections,
        List<@NotNull @Valid LiftSelectionRequest> liftSelections,
        List<@NotNull @Valid EquipmentSelectionRequest> equipmentSelections) {

    public record LodgingSelection(
            @NotBlank String resourceUnitId,
            @NotBlank @Pattern(regexp = "OVERNIGHT|DAY_PASS") String stayMode,
            @NotNull OffsetDateTime startAt,
            @NotNull OffsetDateTime endAt,
            @Positive int guestCount) {
    }
}
