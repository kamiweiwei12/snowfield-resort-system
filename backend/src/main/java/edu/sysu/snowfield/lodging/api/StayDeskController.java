package edu.sysu.snowfield.lodging.api;

import edu.sysu.snowfield.common.web.ApiResponse;
import edu.sysu.snowfield.lodging.application.StayDeskService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.constraints.Positive;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@Validated
@SecurityRequirement(name = "bearerAuth")
@RequestMapping("/api/v1/admin/lodging/items/{itemId}")
public class StayDeskController {
    private final StayDeskService service;

    public StayDeskController(StayDeskService service) {
        this.service = service;
    }

    public record StayResult(String itemId, String occupancyStatus) {}

    @PostMapping("/check-in")
    public ApiResponse<StayResult> checkIn(@PathVariable @Positive long itemId, Authentication user) {
        return handle(itemId, true, user);
    }

    @PostMapping("/check-out")
    public ApiResponse<StayResult> checkOut(@PathVariable @Positive long itemId, Authentication user) {
        return handle(itemId, false, user);
    }

    private ApiResponse<StayResult> handle(long itemId, boolean arrival, Authentication user) {
        String status = service.handle(itemId, arrival, Long.parseLong(user.getName()));
        return ApiResponse.ok(new StayResult(Long.toString(itemId), status));
    }
}
