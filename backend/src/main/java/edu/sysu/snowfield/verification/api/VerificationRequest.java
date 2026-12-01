package edu.sysu.snowfield.verification.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

/** 核销请求 DTO，对应 API_CONTRACT VerificationRequest。 */
public record VerificationRequest(
        @NotBlank String tokenCode,
        @Positive Long liftSlotId) {
}
