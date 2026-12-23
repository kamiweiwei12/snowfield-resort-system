package edu.sysu.snowfield.booking.api;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import edu.sysu.snowfield.booking.application.BookingApplicationService;
import edu.sysu.snowfield.booking.application.CancelOrderCommand;
import edu.sysu.snowfield.booking.application.CancelledOrder;
import edu.sysu.snowfield.booking.application.CreateLodgingOrderCommand;
import edu.sysu.snowfield.booking.application.CreatedLodgingOrder;
import edu.sysu.snowfield.booking.application.OrderCancellationApplicationService;
import edu.sysu.snowfield.common.web.ApiResponse;
import edu.sysu.snowfield.common.web.BusinessException;
import edu.sysu.snowfield.common.web.ErrorCode;
import edu.sysu.snowfield.common.web.PageResponse;
import edu.sysu.snowfield.order.application.OrderQueryApplicationService;
import edu.sysu.snowfield.order.application.OrderQueryApplicationService.OrderDetail;
import edu.sysu.snowfield.order.application.OrderQueryPort.OrderHeader;
import edu.sysu.snowfield.order.application.OrderQueryPort.OrderItem;

@Validated
@RestController
@RequestMapping("/api/v1/orders")
@SecurityRequirement(name = "bearerAuth")
public class OrderController {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final BookingApplicationService bookingService;
    private final OrderCancellationApplicationService cancellationService;
    private final OrderQueryApplicationService queryService;

    public OrderController(BookingApplicationService bookingService,
                           OrderCancellationApplicationService cancellationService,
                           OrderQueryApplicationService queryService) {
        this.bookingService = bookingService;
        this.cancellationService = cancellationService;
        this.queryService = queryService;
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiResponse<OrderResponse>> create(
            @RequestHeader("Idempotency-Key") @NotBlank String idempotencyKey,
            @Valid @RequestBody CreateOrderRequest request,
            Authentication authentication) {
        rejectUnsupportedSelections(request);
        long userId = authenticatedUserId(authentication);
        List<CreateLodgingOrderCommand.LodgingLine> lines = safe(request.lodgingSelections()).stream()
                .map(line -> new CreateLodgingOrderCommand.LodgingLine(
                        positiveId(line.resourceUnitId(), "resourceUnitId"), line.stayMode(),
                        line.startAt(), line.endAt(), line.guestCount()))
                .toList();
        CreatedLodgingOrder created = bookingService.createLodgingOrder(new CreateLodgingOrderCommand(
                userId, idempotencyKey,
                new CreateLodgingOrderCommand.Contact(request.contact().name(), request.contact().phone()),
                request.remark(), lines,
                safe(request.skiSelections()).stream()
                        .map(line -> new CreateLodgingOrderCommand.SkiLine(
                                positiveId(line.skiSessionId(), "skiSessionId"), line.quantity()))
                        .toList(),
                safe(request.liftSelections()).stream()
                        .map(line -> new CreateLodgingOrderCommand.LiftLine(
                                positiveId(line.liftSlotId(), "liftSlotId"), line.quantity()))
                        .toList(),
                safe(request.equipmentSelections()).stream()
                        .map(line -> new CreateLodgingOrderCommand.EquipmentLine(
                                positiveId(line.equipmentModelId(), "equipmentModelId"),
                                line.startAt(), line.endAt(), line.quantity()))
                        .toList(),
                request.expectedTotal()));
        OrderResponse response = toResponse(queryService.findDetail(created.orderId(), userId, false));
        HttpStatus status = created.replayed() ? HttpStatus.OK : HttpStatus.CREATED;
        return ResponseEntity.status(status).body(ApiResponse.ok(response));
    }

    @GetMapping(value = "/me", produces = MediaType.APPLICATION_JSON_VALUE)
    public ApiResponse<PageResponse<OrderSummaryResponse>> mine(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            Authentication authentication) {
        var result = queryService.findMine(authenticatedUserId(authentication), page, size);
        int totalPages = result.totalElements() == 0 ? 0
                : (int) ((result.totalElements() + size - 1) / size);
        List<OrderSummaryResponse> content = result.content().stream()
                .map(OrderController::toSummary)
                .toList();
        return ApiResponse.ok(new PageResponse<>(page, size, result.totalElements(), totalPages, content));
    }

    @GetMapping(value = "/{orderId}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ApiResponse<OrderResponse> detail(@PathVariable long orderId, Authentication authentication) {
        return ApiResponse.ok(toResponse(queryService.findDetail(
                orderId, authenticatedUserId(authentication), isAdmin(authentication))));
    }

    @PostMapping(value = "/{orderId}/cancel", produces = MediaType.APPLICATION_JSON_VALUE)
    public ApiResponse<CancelOrderResponse> cancel(
            @PathVariable long orderId,
            @RequestHeader("Idempotency-Key") @NotBlank String idempotencyKey,
            Authentication authentication) {
        CancelledOrder cancelled = cancellationService.cancel(new CancelOrderCommand(
                orderId, authenticatedUserId(authentication), idempotencyKey, isAdmin(authentication)));
        return ApiResponse.ok(new CancelOrderResponse(Long.toString(cancelled.orderId()),
                cancelled.status(), cancelled.refunded(), cancelled.replayed()));
    }

    private static OrderSummaryResponse toSummary(OrderHeader order) {
        return new OrderSummaryResponse(Long.toString(order.orderId()), order.orderNo(), order.status(),
                order.currency(), order.totalAmount(), order.expiresAt(), order.createdAt(), order.updatedAt());
    }

    private static OrderResponse toResponse(OrderDetail detail) {
        OrderHeader order = detail.header();
        List<OrderResponse.OrderItemResponse> items = detail.items().stream()
                .map(OrderController::toItem)
                .toList();
        return new OrderResponse(Long.toString(order.orderId()), order.orderNo(), order.status(),
                order.currency(), order.totalAmount(), order.expiresAt(),
                new OrderResponse.ContactResponse(order.contactName(), order.contactPhone()), order.remark(),
                List.of(), items, order.createdAt(), order.updatedAt());
    }

    private static OrderResponse.OrderItemResponse toItem(OrderItem item) {
        OrderResponse.LodgingResponse lodging = item.resourceUnitId() == null ? null
                : new OrderResponse.LodgingResponse(Long.toString(item.resourceUnitId()), item.stayMode(),
                item.startAt(), item.endAt(), item.guestCount(), item.occupancyStatus());
        OrderResponse.SkiResponse ski = item.skiSessionId() == null ? null
                : new OrderResponse.SkiResponse(Long.toString(item.skiSessionId()),
                item.skiStartAt(), item.skiEndAt());
        OrderResponse.LiftResponse lift = item.liftSlotId() == null ? null
                : new OrderResponse.LiftResponse(Long.toString(item.liftSlotId()),
                item.liftStartAt(), item.liftEndAt());
        OrderResponse.EquipmentResponse equipment = item.rentalId() == null ? null
                : new OrderResponse.EquipmentResponse(Long.toString(item.rentalModelId()), item.rentalModelCode(),
                item.rentalModelName(), item.rentalTrackingMode(),
                new OrderResponse.RentalPeriodResponse(item.rentalStartAt(), item.rentalEndAt()),
                item.rentalStatus(), item.rentalQuantity(), item.rentalDepositAmount(),
                item.rentalAssetCodes() == null ? List.of() : item.rentalAssetCodes(),
                item.rentalPickedUpAt(), item.rentalOverdueAt(), item.rentalReturnedAt());
        return new OrderResponse.OrderItemResponse(Long.toString(item.orderItemId()), item.itemType(),
                item.itemName(), item.status(), item.quantity(), item.unitPrice(), item.subtotal(),
                parseJson(item.priceExplanationJson()), lodging, ski, lift, equipment);
    }

    private static JsonNode parseJson(String value) {
        if (value == null) {
            return null;
        }
        try {
            return JSON.readTree(value);
        } catch (JacksonException ex) {
            throw new IllegalStateException("订单价格解释不是合法JSON", ex);
        }
    }

    private static void rejectUnsupportedSelections(CreateOrderRequest request) {
        if (notEmpty(request.packageSelections())) {
            throw new BusinessException(ErrorCode.PACKAGE_NOT_AVAILABLE,
                    "套餐订单项将在对应后端模块完成后启用");
        }
    }

    private static <T> List<T> safe(List<T> values) {
        return values == null ? List.of() : values;
    }

    private static boolean notEmpty(List<?> values) {
        return values != null && !values.isEmpty();
    }

    private static long positiveId(String value, String field) {
        try {
            long id = Long.parseLong(value);
            if (id > 0) {
                return id;
            }
        } catch (NumberFormatException ignored) {
            // 统一转为公开校验错误，不返回解析实现细节。
        }
        throw new BusinessException(ErrorCode.VALIDATION_FAILED, field + "必须是正整数ID");
    }

    private static long authenticatedUserId(Authentication authentication) {
        return Long.parseLong(authentication.getName());
    }

    private static boolean isAdmin(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
    }
}
