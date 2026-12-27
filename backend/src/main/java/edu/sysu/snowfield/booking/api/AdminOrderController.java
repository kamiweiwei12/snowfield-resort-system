package edu.sysu.snowfield.booking.api;

import edu.sysu.snowfield.common.web.ApiResponse;
import edu.sysu.snowfield.common.web.PageResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.constraints.*;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import edu.sysu.snowfield.order.application.OrderQueryApplicationService;

@RestController
@Validated
@SecurityRequirement(name = "bearerAuth")
@RequestMapping("/api/v1/admin/orders")
public class AdminOrderController {
    private final OrderQueryApplicationService orders;

    public AdminOrderController(OrderQueryApplicationService orders) {
        this.orders = orders;
    }

    @GetMapping
    public ApiResponse<PageResponse<OrderSummaryResponse>> search(
            @RequestParam(required = false) @Size(max = 64) String orderNo,
            @RequestParam(required = false) @Pattern(regexp = "PENDING_PAYMENT|CONFIRMED|IN_USE|COMPLETED|CANCELLED|EXPIRED") String status,
            @RequestParam(required = false) @Pattern(regexp = "ARRIVALS|IN_HOUSE|DEPARTURES") String stayFilter,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        var result = orders.search(orderNo, status, stayFilter, page, size);
        return ApiResponse.ok(new PageResponse<>(page, size, result.totalElements(),
                (int) Math.ceil((double) result.totalElements() / size),
                result.content().stream().map(OrderController::toSummary).toList()));
    }
}
