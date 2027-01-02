package edu.sysu.snowfield.booking.api;

import java.time.OffsetDateTime;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;


public record CreateOrderRequest(
        @NotBlank String expectedTotal,
        @NotNull @Valid ContactRequest contact,
        @Size(max = 500) String remark,
        List<@NotNull @Valid LodgingSelectionRequest> lodgingSelections,
        @Size(max = 20) List<@NotNull @Valid PackageSelection> packageSelections,
        List<@NotNull @Valid SkiSelectionRequest> skiSelections,
        List<@NotNull @Valid LiftSelectionRequest> liftSelections,
        List<@NotNull @Valid EquipmentSelectionRequest> equipmentSelections) {

    public record ContactRequest(
            @NotBlank @Size(max = 64) String name,
            @NotBlank @Size(max = 32)
            @Pattern(regexp = "^\\+?(?:[0-9][ -]?){6,14}[0-9]$",
                    message = "请输入含 7 至 15 位数字的联系电话，可带前缀 +，数字间可用空格或短横线分隔")
            String phone) {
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
