package edu.sysu.snowfield.winter.api;

import java.time.OffsetDateTime;
import java.util.List;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import edu.sysu.snowfield.common.web.ApiResponse;
import edu.sysu.snowfield.common.web.PageResponse;
import edu.sysu.snowfield.winter.application.WinterCatalogApplicationService;
import edu.sysu.snowfield.winter.application.WinterCatalogPort;

@Validated
@RestController
@RequestMapping(value = "/api/v1", produces = MediaType.APPLICATION_JSON_VALUE)
public class WinterCatalogController {

    private final WinterCatalogApplicationService catalog;

    public WinterCatalogController(WinterCatalogApplicationService catalog) {
        this.catalog = catalog;
    }

    @GetMapping("/ski/products")
    public ApiResponse<List<SkiProductResponse>> products(
            @RequestParam @Positive long campgroundId,
            @RequestParam(required = false) String productKind) {
        return ApiResponse.ok(catalog.products(campgroundId, productKind).stream()
                .map(WinterCatalogController::product).toList());
    }

    @GetMapping("/ski/sessions")
    public ApiResponse<PageResponse<SkiSessionResponse>> sessions(
            @RequestParam @Positive long campgroundId,
            @RequestParam(required = false) String productKind,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime to,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        var result = catalog.sessions(campgroundId, productKind, from, to, page, size);
        return ApiResponse.ok(page(page, size, result.totalElements(),
                result.content().stream().map(WinterCatalogController::session).toList()));
    }

    @GetMapping("/lifts/slots")
    public ApiResponse<PageResponse<LiftSlotResponse>> liftSlots(
            @RequestParam @Positive long campgroundId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime to,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        var result = catalog.liftSlots(campgroundId, from, to, page, size);
        return ApiResponse.ok(page(page, size, result.totalElements(),
                result.content().stream().map(WinterCatalogController::slot).toList()));
    }

    private static SkiProductResponse product(WinterCatalogPort.SkiProductView value) {
        return new SkiProductResponse(Long.toString(value.id()), Long.toString(value.campgroundId()),
                value.code(), value.name(), value.productKind(), value.basePrice().toPlainString(), value.currency());
    }

    private static SkiSessionResponse session(WinterCatalogPort.SkiSessionView value) {
        return new SkiSessionResponse(Long.toString(value.id()), Long.toString(value.productId()),
                value.productCode(), value.productName(), value.productKind(), value.startAt(), value.endAt(),
                value.capacity(), value.remainingCapacity(), value.basePrice().toPlainString(), value.currency());
    }

    private static LiftSlotResponse slot(WinterCatalogPort.LiftSlotView value) {
        return new LiftSlotResponse(Long.toString(value.id()), Long.toString(value.liftId()), value.liftCode(),
                value.liftName(), value.startAt(), value.endAt(), value.capacity(), value.remainingCapacity(),
                value.basePrice().toPlainString(), value.currency());
    }

    private static <T> PageResponse<T> page(int page, int size, long total, List<T> content) {
        int totalPages = total == 0 ? 0 : (int) ((total + size - 1) / size);
        return new PageResponse<>(page, size, total, totalPages, content);
    }

    public record SkiProductResponse(String id, String campgroundId, String code, String name,
                                     String productKind, String basePrice, String currency) {
    }

    public record SkiSessionResponse(String id, String productId, String productCode, String productName,
                                     String productKind, OffsetDateTime startAt, OffsetDateTime endAt,
                                     int capacity, int remainingCapacity, String basePrice, String currency) {
    }

    public record LiftSlotResponse(String id, String liftId, String liftCode, String liftName,
                                   OffsetDateTime startAt, OffsetDateTime endAt, int capacity,
                                   int remainingCapacity, String basePrice, String currency) {
    }
}
