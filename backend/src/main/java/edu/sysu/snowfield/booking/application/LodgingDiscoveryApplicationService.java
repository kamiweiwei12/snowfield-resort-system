package edu.sysu.snowfield.booking.application;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import edu.sysu.snowfield.catalog.application.CatalogBrowsePort;
import edu.sysu.snowfield.catalog.application.CatalogQueryPort;
import edu.sysu.snowfield.catalog.application.ResourceSnapshot;
import edu.sysu.snowfield.common.web.BusinessException;
import edu.sysu.snowfield.common.web.ErrorCode;
import edu.sysu.snowfield.lodging.application.LodgingReservationPort;
import edu.sysu.snowfield.pricing.application.PricingQueryPort;
import edu.sysu.snowfield.pricing.domain.PriceCalculator;

/** 公共住宿可用性与报价；查询结果是快照，创建订单仍由数据库排斥约束最终裁决。 */
@Service
public class LodgingDiscoveryApplicationService {

    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");
    private static final Set<String> STAY_MODES = Set.of("OVERNIGHT", "DAY_PASS");
    private static final Set<String> RESOURCE_KINDS = Set.of(
            "GRASS_SITE", "PLATFORM_SITE", "RV_SITE", "HOMESTAY_ROOM", "CABIN");

    private final CatalogBrowsePort browse;
    private final CatalogQueryPort catalog;
    private final PricingQueryPort pricing;
    private final LodgingReservationPort lodging;

    public LodgingDiscoveryApplicationService(CatalogBrowsePort browse,
                                              CatalogQueryPort catalog,
                                              PricingQueryPort pricing,
                                              LodgingReservationPort lodging) {
        this.browse = browse;
        this.catalog = catalog;
        this.pricing = pricing;
        this.lodging = lodging;
    }

    @Transactional(readOnly = true)
    public AvailabilityPage availability(AvailabilityQuery query) {
        validateSelection(query.campgroundId(), query.stayMode(), query.startAt(), query.endAt(),
                query.guestCount());
        if (query.resourceKind() != null && !RESOURCE_KINDS.contains(query.resourceKind())) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "resourceKind不是受支持的资源类型");
        }
        if (query.page() < 0 || query.size() < 1 || query.size() > 100) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "page必须大于等于0，size必须为1至100");
        }

        List<CatalogBrowsePort.ResourceView> available = browse.findCandidates(
                        query.campgroundId(), query.stayMode(), query.guestCount(), query.resourceKind())
                .stream()
                .filter(resource -> catalog.isOpenForStay(
                        resource.id(), query.stayMode(), query.startAt(), query.endAt()))
                .filter(resource -> !catalog.hasActiveMaintenanceOverlap(
                        resource.id(), query.startAt(), query.endAt()))
                .filter(resource -> !lodging.hasActiveOverlap(
                        resource.id(), query.startAt(), query.endAt()))
                .toList();

        long offset;
        try {
            offset = Math.multiplyExact((long) query.page(), query.size());
        } catch (ArithmeticException ex) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "分页参数超出范围");
        }
        int from = (int) Math.min(offset, available.size());
        int to = Math.min(from + query.size(), available.size());
        return new AvailabilityPage(query.page(), query.size(), available.size(), available.subList(from, to));
    }

    @Transactional(readOnly = true)
    public Quote quote(List<QuoteLine> lines) {
        if (lines == null || lines.isEmpty() || lines.stream().anyMatch(java.util.Objects::isNull)) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "至少需要一个住宿报价项");
        }
        Set<Long> resourceIds = new HashSet<>();
        Long campgroundId = null;
        List<PricedQuoteLine> priced = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;

        for (QuoteLine line : lines) {
            validateSelection(1, line.stayMode(), line.startAt(), line.endAt(), line.guestCount());
            if (line.resourceUnitId() <= 0 || !resourceIds.add(line.resourceUnitId())) {
                throw new BusinessException(ErrorCode.VALIDATION_FAILED,
                        "资源ID必须为正数且同一报价不能重复选择资源");
            }
            ResourceSnapshot resource = catalog.findResourceUnit(line.resourceUnitId())
                    .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND));
            if (campgroundId == null) {
                campgroundId = resource.campgroundId();
            } else if (!campgroundId.equals(resource.campgroundId())) {
                throw new BusinessException(ErrorCode.VALIDATION_FAILED, "一个报价内的资源必须属于同一营地");
            }
            ensureAvailable(line, resource);
            PricedQuoteLine result = price(line, resource);
            priced.add(result);
            total = total.add(result.subtotal());
        }
        return new Quote("CNY", total.setScale(2, RoundingMode.HALF_UP), priced);
    }

    private void ensureAvailable(QuoteLine line, ResourceSnapshot resource) {
        if (!catalog.supportsStayMode(resource.resourceTypeId(), line.stayMode())) {
            throw new BusinessException(ErrorCode.RESOURCE_NOT_OPEN, "资源不支持所选住宿模式");
        }
        if (line.guestCount() > resource.capacity()) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "入住人数超过资源容量");
        }
        if (!catalog.isOpenForStay(line.resourceUnitId(), line.stayMode(), line.startAt(), line.endAt())
                || catalog.hasActiveMaintenanceOverlap(line.resourceUnitId(), line.startAt(), line.endAt())) {
            throw new BusinessException(ErrorCode.RESOURCE_NOT_OPEN);
        }
        if (lodging.hasActiveOverlap(line.resourceUnitId(), line.startAt(), line.endAt())) {
            throw new BusinessException(ErrorCode.BOOKING_CONFLICT);
        }
    }

    private PricedQuoteLine price(QuoteLine line, ResourceSnapshot resource) {
        List<DailyPrice> days = new ArrayList<>();
        BigDecimal subtotal = BigDecimal.ZERO;
        for (LocalDate date : CreateLodgingOrderCommand.serviceDates(
                line.stayMode(), line.startAt(), line.endAt(), BUSINESS_ZONE)) {
            PriceCalculator.Result result = PriceCalculator.priceFor(resource.basePrice(), pricing.findRulesFor(
                    resource.campgroundId(), resource.resourceTypeId(), line.stayMode(), date));
            if (result.hasConflict()) {
                throw new BusinessException(ErrorCode.PRICE_RULE_CONFLICT,
                        "日期%s在优先级%s存在多条价格规则".formatted(date, result.conflict().priority()),
                        java.util.Map.of("serviceDate", date.toString()));
            }
            subtotal = subtotal.add(result.unitPrice());
            days.add(new DailyPrice(date, result.unitPrice(),
                    result.winner() == null ? null : result.winner().ruleId(), result.explanation(date)));
        }
        subtotal = subtotal.setScale(2, RoundingMode.HALF_UP);
        return new PricedQuoteLine(line.resourceUnitId(), resource.name(), line.stayMode(), line.startAt(),
                line.endAt(), line.guestCount(), subtotal, subtotal, days);
    }

    private static void validateSelection(long campgroundId, String stayMode, OffsetDateTime startAt,
                                          OffsetDateTime endAt, int guestCount) {
        if (campgroundId <= 0 || !STAY_MODES.contains(stayMode) || startAt == null || endAt == null
                || !endAt.isAfter(startAt) || guestCount <= 0) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "可用性/报价参数无效");
        }
        if (CreateLodgingOrderCommand.serviceDates(stayMode, startAt, endAt, BUSINESS_ZONE).isEmpty()) {
            throw new BusinessException(ErrorCode.INVALID_TIME_RANGE);
        }
    }

    public record AvailabilityQuery(long campgroundId, String stayMode, OffsetDateTime startAt,
                                    OffsetDateTime endAt, int guestCount, String resourceKind,
                                    int page, int size) {
    }

    public record AvailabilityPage(int page, int size, long totalElements,
                                   List<CatalogBrowsePort.ResourceView> content) {
    }

    public record QuoteLine(long resourceUnitId, String stayMode, OffsetDateTime startAt,
                            OffsetDateTime endAt, int guestCount) {
    }

    public record DailyPrice(LocalDate serviceDate, BigDecimal amount, Long ruleId, String explanation) {
    }

    public record PricedQuoteLine(long resourceUnitId, String resourceName, String stayMode,
                                  OffsetDateTime startAt, OffsetDateTime endAt, int guestCount,
                                  BigDecimal unitPrice, BigDecimal subtotal, List<DailyPrice> dailyPrices) {
    }

    public record Quote(String currency, BigDecimal totalAmount, List<PricedQuoteLine> items) {
    }
}
