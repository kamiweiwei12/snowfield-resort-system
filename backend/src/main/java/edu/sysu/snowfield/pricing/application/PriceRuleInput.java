package edu.sysu.snowfield.pricing.application;

import java.time.LocalDate;
import java.util.Set;
import jakarta.validation.constraints.*;

public record PriceRuleInput(
        @NotNull @Positive Long campgroundId, @Positive Long resourceTypeId,
        @Pattern(regexp = "OVERNIGHT|DAY_PASS") String stayMode,
        @NotNull @Pattern(regexp = "WEEKEND|SEASON|HOLIDAY|SPECIAL_DATE|MANUAL_OVERRIDE") String ruleType,
        @NotNull @Pattern(regexp = "FIXED|MULTIPLIER|ADDITION") String operation,
        @NotNull @Pattern(regexp = "[0-9]{1,10}([.][0-9]{1,2})?") String value,
        @NotNull Integer priority, @NotNull LocalDate validFrom, @NotNull LocalDate validTo,
        @NotNull Boolean enabled, @Size(max = 255) String description,
        @NotNull Set<@NotNull @Min(1) @Max(7) Integer> weekdays,
        @NotNull Set<@NotNull LocalDate> dates) {}
