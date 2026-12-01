package edu.sysu.snowfield.winter.application;

import java.time.OffsetDateTime;
import java.util.List;

import org.springframework.stereotype.Service;

import edu.sysu.snowfield.common.web.BusinessException;
import edu.sysu.snowfield.common.web.ErrorCode;

@Service
public class WinterCatalogApplicationService {

    private final WinterCatalogPort catalog;

    public WinterCatalogApplicationService(WinterCatalogPort catalog) {
        this.catalog = catalog;
    }

    public List<WinterCatalogPort.SkiProductView> products(long campgroundId, String productKind) {
        validateKind(productKind);
        return catalog.findProducts(campgroundId, productKind);
    }

    public Page<WinterCatalogPort.SkiSessionView> sessions(long campgroundId, String productKind,
                                                            OffsetDateTime from, OffsetDateTime to,
                                                            int page, int size) {
        validateKind(productKind);
        validateWindow(from, to);
        long total = catalog.countSessions(campgroundId, productKind, from, to);
        return new Page<>(total, catalog.findSessions(
                campgroundId, productKind, from, to, (long) page * size, size));
    }

    public Page<WinterCatalogPort.LiftSlotView> liftSlots(long campgroundId,
                                                          OffsetDateTime from, OffsetDateTime to,
                                                          int page, int size) {
        validateWindow(from, to);
        long total = catalog.countLiftSlots(campgroundId, from, to);
        return new Page<>(total, catalog.findLiftSlots(
                campgroundId, from, to, (long) page * size, size));
    }

    private static void validateKind(String productKind) {
        if (productKind != null && !"SKI_TICKET".equals(productKind) && !"SKI_LESSON".equals(productKind)) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED,
                    "productKind必须是SKI_TICKET或SKI_LESSON");
        }
    }

    private static void validateWindow(OffsetDateTime from, OffsetDateTime to) {
        if (from == null || to == null || !to.isAfter(from)) {
            throw new BusinessException(ErrorCode.INVALID_TIME_RANGE, "查询结束时间必须晚于开始时间");
        }
    }

    public record Page<T>(long totalElements, List<T> content) {
    }
}
