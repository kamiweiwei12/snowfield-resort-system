package edu.sysu.snowfield.verification.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;

import edu.sysu.snowfield.common.web.ApiResponse;
import edu.sysu.snowfield.common.web.BusinessException;
import edu.sysu.snowfield.common.web.ErrorCode;
import edu.sysu.snowfield.verification.application.VerificationApplicationService;
import edu.sysu.snowfield.verification.application.VerificationCommand;
import edu.sysu.snowfield.verification.application.VerificationResult;

/** ADMIN 核销端点。权限由 SecurityConfig 的 /api/v1/verifications → ADMIN 规则强制。 */
@Validated
@RestController
@RequestMapping("/api/v1")
public class VerificationController {

    private final VerificationApplicationService verificationService;

    public VerificationController(VerificationApplicationService verificationService) {
        this.verificationService = verificationService;
    }

    @PostMapping(value = "/verifications", consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    @SecurityRequirement(name = "bearerAuth")
    public ApiResponse<VerificationResponse> verify(
            @RequestHeader("Idempotency-Key") @NotBlank String idempotencyKey,
            @Valid @RequestBody VerificationRequest request,
            Authentication authentication) {
        long operatorId = Long.parseLong(authentication.getName());
        VerificationResult result = verificationService.verify(new VerificationCommand(
                request.tokenCode(), request.liftSlotId(), idempotencyKey, operatorId));

        if (!result.accepted()) {
            throw new BusinessException(ErrorCode.valueOf(result.failureCode()),
                    "核销未通过：" + result.failureCode());
        }
        return ApiResponse.ok(new VerificationResponse(
                Long.toString(result.eventId()),
                Long.toString(result.tokenId()),
                Long.toString(result.orderItemId()),
                "USED",
                "ACCEPTED",
                result.verifiedAt(),
                result.liftSlotId() == null ? null : Long.toString(result.liftSlotId()),
                Long.toString(result.operatorId())));
    }
}
