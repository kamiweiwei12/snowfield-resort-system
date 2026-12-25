package edu.sysu.snowfield.booking.api;

import java.time.OffsetDateTime;
import java.time.LocalDate;
import edu.sysu.snowfield.booking.application.BookingApplicationService;
import edu.sysu.snowfield.booking.application.BookingApplicationService.*;
import edu.sysu.snowfield.booking.application.CreateLodgingOrderCommand;
import edu.sysu.snowfield.booking.application.CreateLodgingOrderCommand.*;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

import org.springframework.http.MediaType;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import edu.sysu.snowfield.booking.application.LodgingDiscoveryApplicationService;
import edu.sysu.snowfield.common.web.ApiResponse;
import edu.sysu.snowfield.common.web.BusinessException;
import edu.sysu.snowfield.common.web.ErrorCode;
import edu.sysu.snowfield.common.web.PageResponse;

@Validated
@RestController
@RequestMapping(value = "/api/v1", produces = MediaType.APPLICATION_JSON_VALUE)
public class DiscoveryController {

    private final LodgingDiscoveryApplicationService discovery;

    private final BookingApplicationService booking;

    public DiscoveryController(LodgingDiscoveryApplicationService discovery, BookingApplicationService booking) {
        this.booking = booking;
        this.discovery = discovery;
    }

    @GetMapping("/availability/resources")
    public ApiResponse<PageResponse<AvailabilityResourceResponse>> availability(
            @RequestParam @Positive long campgroundId,
            @RequestParam @NotBlank @Pattern(regexp = "OVERNIGHT|DAY_PASS") String stayMode,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime startAt,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime endAt,
            @RequestParam @Positive int guestCount,
            @RequestParam(required = false) String resourceKind,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        var result = discovery.availability(new LodgingDiscoveryApplicationService.AvailabilityQuery(
                campgroundId, stayMode, startAt, endAt, guestCount, resourceKind, page, size));
        int totalPages = result.totalElements() == 0 ? 0
                : (int) ((result.totalElements() + size - 1) / size);
        return ApiResponse.ok(new PageResponse<>(page, size, result.totalElements(), totalPages,
                result.content().stream().map(resource -> new AvailabilityResourceResponse(
                        Long.toString(resource.id()), Long.toString(resource.resourceTypeId()),
                        Long.toString(resource.campgroundId()), resource.code(), resource.name(),
                        resource.resourceTypeName(), resource.kind(), resource.capacity(),
                        resource.basePrice().toPlainString(), resource.currency(), resource.stayModes()))
                        .toList()));
    }

    @GetMapping("/packages")
    public ApiResponse<PageResponse<CatalogOffer>> packages(
            @RequestParam @Positive long campgroundId, @RequestParam LocalDate arrivalDate,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        var offers = booking.catalog(campgroundId, arrivalDate);
        int start = (int) Math.min((long) page * size, offers.size());
        return ApiResponse.ok(new PageResponse<>(page, size, (long) offers.size(),
                (offers.size() + size - 1) / size, offers.subList(start, Math.min(start + size, offers.size()))));
    }

    private static <T> List<T> safe(List<T> list) { return list == null ? List.of() : list; }

    private QuoteResponse mixed(QuoteRequest request) {
        var quote = booking.quotePackages(new CreateLodgingOrderCommand(0, null, null, null,
                request.lodgingSelections().stream().map(l -> new LodgingLine(positiveId(l.resourceUnitId()),
                        l.stayMode(), l.startAt(), l.endAt(), l.guestCount())).toList(),
                safe(request.skiSelections()).stream().map(l -> new SkiLine(positiveId(l.skiSessionId()), l.quantity())).toList(),
                safe(request.liftSelections()).stream().map(l -> new LiftLine(positiveId(l.liftSlotId()), l.quantity())).toList(),
                safe(request.equipmentSelections()).stream().map(l -> new EquipmentLine(positiveId(l.equipmentModelId()),
                        l.startAt(), l.endAt(), l.quantity())).toList(), null, PackageSelection.convert(request.packageSelections())));
        return new QuoteResponse("CNY", quote.totalAmount(), quote.items().stream().map(item -> {
            var l = item.selection();
            return new QuoteItemResponse(Long.toString(l.resourceUnitId()), item.name(), l.stayMode(), l.startAt(),
                    l.endAt(), l.guestCount(), item.subtotal(), item.subtotal(), item.days().stream()
                    .map(d -> new DailyPriceResponse(d.serviceDate().toString(), d.amount().toPlainString(),
                            d.ruleId() == null ? null : d.ruleId().toString(),
                            d.ruleId() == null ? "基础价" : d.ruleNameSnapshot())).toList(), item.packageIndex());
        }).toList(), quote.packages(), quote.winterItems());
    }

    @PostMapping(value = "/quotes", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ApiResponse<QuoteResponse> quote(@Valid @RequestBody QuoteRequest request) {
        if (notEmpty(request.packageSelections())) return ApiResponse.ok(mixed(request));
        rejectUnsupportedSelections(request);
        var quote = discovery.quote(request.lodgingSelections().stream()
                .map(line -> new LodgingDiscoveryApplicationService.QuoteLine(
                        positiveId(line.resourceUnitId()), line.stayMode(), line.startAt(), line.endAt(),
                        line.guestCount()))
                .toList());
        return ApiResponse.ok(new QuoteResponse(quote.currency(), quote.totalAmount().toPlainString(),
                quote.items().stream().map(item -> new QuoteItemResponse(
                        Long.toString(item.resourceUnitId()), item.resourceName(), item.stayMode(), item.startAt(),
                        item.endAt(), item.guestCount(), item.unitPrice().toPlainString(),
                        item.subtotal().toPlainString(), item.dailyPrices().stream()
                        .map(day -> new DailyPriceResponse(day.serviceDate().toString(), day.amount().toPlainString(),
                                day.ruleId() == null ? null : Long.toString(day.ruleId()), day.explanation()))
                        .toList(), null)).toList(), List.of(), List.of()));
    }

    private static void rejectUnsupportedSelections(QuoteRequest request) {
        if (notEmpty(request.skiSelections())
                || notEmpty(request.liftSelections()) || notEmpty(request.equipmentSelections())) {
            throw new BusinessException(ErrorCode.PACKAGE_NOT_AVAILABLE,
                    "单独选购冬季项目请在结算页确认价格");
        }
    }

    private static boolean notEmpty(List<?> values) {
        return values != null && !values.isEmpty();
    }

    private static long positiveId(String value) {
        try {
            long id = Long.parseLong(value);
            if (id > 0) {
                return id;
            }
        } catch (NumberFormatException ignored) {
            // 转为公开校验错误。
        }
        throw new BusinessException(ErrorCode.VALIDATION_FAILED, "resourceUnitId必须是正整数ID");
    }

    public record QuoteResponse(String currency, String totalAmount, List<QuoteItemResponse> items,
                                List<PackageQuote> packages, List<WinterQuote> winterItems) {
    }

    public record AvailabilityResourceResponse(
            String id, String resourceTypeId, String campgroundId, String code, String name,
            String resourceTypeName, String kind, int capacity, String basePrice,
            String currency, List<String> stayModes) {
    }

    public record QuoteItemResponse(String resourceUnitId, String resourceName, String stayMode,
                                    OffsetDateTime startAt, OffsetDateTime endAt, int guestCount,
                                    String unitPrice, String subtotal, List<DailyPriceResponse> dailyPrices, Integer packageIndex) {
    }

    public record DailyPriceResponse(String serviceDate, String amount, String ruleId, String explanation) {
    }
}
