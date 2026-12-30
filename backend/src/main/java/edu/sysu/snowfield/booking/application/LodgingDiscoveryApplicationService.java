package edu.sysu.snowfield.booking.application;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import edu.sysu.snowfield.catalog.application.CatalogBrowsePort;
import edu.sysu.snowfield.catalog.application.CatalogQueryPort;
import edu.sysu.snowfield.common.web.BusinessException;
import edu.sysu.snowfield.common.web.ErrorCode;
import edu.sysu.snowfield.lodging.application.LodgingReservationPort;

/** 公共住宿可用性；查询结果是快照，创建订单仍由数据库排斥约束最终裁决。 */
@Service
public class LodgingDiscoveryApplicationService {

    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");
    private static final Set<String> STAY_MODES = Set.of("OVERNIGHT", "DAY_PASS");
    private static final Set<String> RESOURCE_KINDS = Set.of(
            "GRASS_SITE", "PLATFORM_SITE", "RV_SITE", "HOMESTAY_ROOM", "CABIN");

    private final CatalogBrowsePort browse;
    private final CatalogQueryPort catalog;
    private final LodgingReservationPort lodging;

    public LodgingDiscoveryApplicationService(CatalogBrowsePort browse,
                                              CatalogQueryPort catalog,
                                              LodgingReservationPort lodging) {
        this.browse = browse;
        this.catalog = catalog;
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

    private static void validateSelection(long campgroundId, String stayMode, OffsetDateTime startAt,
                                          OffsetDateTime endAt, int guestCount) {
        if (campgroundId <= 0 || !STAY_MODES.contains(stayMode) || startAt == null || endAt == null
                || !endAt.isAfter(startAt) || guestCount <= 0) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "可用性/报价参数无效");
        }
        BookingApplicationService.requireActivePeriod(startAt, endAt);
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

}
