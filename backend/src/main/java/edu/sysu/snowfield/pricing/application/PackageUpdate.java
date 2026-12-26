package edu.sysu.snowfield.pricing.application;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import jakarta.validation.constraints.*;

public record PackageUpdate(
        @NotNull @Positive Long campgroundId,
        @NotNull @Pattern(regexp = "0[.][0-9]{2}|1[.]00") String pricingValue,
        @NotNull LocalDate validFrom, @NotNull LocalDate validTo,
        @NotNull Boolean enabled, @NotNull OffsetDateTime updatedAt) {}
