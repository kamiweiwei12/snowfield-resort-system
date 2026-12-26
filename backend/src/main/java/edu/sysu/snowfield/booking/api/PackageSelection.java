package edu.sysu.snowfield.booking.api;

import java.time.OffsetDateTime;
import java.util.List;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import edu.sysu.snowfield.booking.application.CreateLodgingOrderCommand.Bundle;
import edu.sysu.snowfield.booking.application.CreateLodgingOrderCommand.Choice;
import edu.sysu.snowfield.common.web.BusinessException;
import edu.sysu.snowfield.common.web.ErrorCode;

public record PackageSelection(@NotBlank String packageOfferId,
                               @NotEmpty @Size(max = 3) List<@NotNull @Valid Part> components) {
    public record Part(@NotBlank String packageComponentId, @NotBlank String itemType, @Positive int quantity,
                       String resourceUnitId, String stayMode, OffsetDateTime startAt, OffsetDateTime endAt,
                       Integer guestCount, String skiSessionId, String liftSlotId, String equipmentModelId) {
        Choice choice() {
            boolean room = itemType.equals("LODGING");
            boolean gear = itemType.equals("EQUIPMENT_RENTAL");
            boolean ski = itemType.equals("SKI_TICKET") || itemType.equals("SKI_LESSON");
            if (!(room || gear || ski) || liftSlotId != null || room != (resourceUnitId != null)
                    || gear != (equipmentModelId != null) || ski != (skiSessionId != null)
                    || ski != (startAt == null) || ski != (endAt == null)
                    || room != (guestCount != null) || (room ? !"OVERNIGHT".equals(stayMode) : stayMode != null)) {
                throw invalid();
            }
            return new Choice(id(packageComponentId), itemType,
                    id(room ? resourceUnitId : gear ? equipmentModelId : skiSessionId),
                    quantity, startAt, endAt, guestCount);
        }
    }

    static List<Bundle> convert(List<PackageSelection> selections) {
        if (selections == null) return List.of();
        return selections.stream().map(s -> new Bundle(id(s.packageOfferId()),
                s.components().stream().map(Part::choice).toList())).toList();
    }

    private static long id(String value) {
        try {
            long id = Long.parseLong(value);
            if (id > 0) return id;
        } catch (NumberFormatException ignored) {
            // Invalid IDs share the public validation response.
        }
        throw invalid();
    }

    private static BusinessException invalid() {
        return new BusinessException(ErrorCode.VALIDATION_FAILED, "请核对套餐组件和目标字段");
    }
}
