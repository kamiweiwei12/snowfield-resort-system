package edu.sysu.snowfield.winter.infrastructure.persistence;

import java.time.OffsetDateTime;
import java.util.List;

import org.springframework.stereotype.Component;

import edu.sysu.snowfield.winter.application.WinterCatalogPort;

@Component
public class WinterCatalogAdapter implements WinterCatalogPort {

    private final WinterCatalogMapper mapper;

    public WinterCatalogAdapter(WinterCatalogMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public List<SkiProductView> findProducts(long campgroundId, String productKind) {
        return mapper.findProducts(campgroundId, productKind).stream()
                .map(row -> new SkiProductView(row.skiProductId(), row.campgroundId(), row.code(), row.name(),
                        row.productKind(), row.basePrice(), row.currency()))
                .toList();
    }

    @Override
    public long countSessions(long campgroundId, String productKind, OffsetDateTime from, OffsetDateTime to) {
        return mapper.countSessions(campgroundId, productKind, from, to);
    }

    @Override
    public List<SkiSessionView> findSessions(long campgroundId, String productKind,
                                              OffsetDateTime from, OffsetDateTime to, long offset, int size) {
        return mapper.findSessions(campgroundId, productKind, from, to, offset, size).stream()
                .map(row -> new SkiSessionView(row.skiSessionId(), row.skiProductId(), row.productCode(),
                        row.productName(), row.productKind(), row.startAt(), row.endAt(), row.capacity(),
                        row.remainingCapacity(), row.basePrice(), row.currency()))
                .toList();
    }

    @Override
    public long countLiftSlots(long campgroundId, OffsetDateTime from, OffsetDateTime to) {
        return mapper.countLiftSlots(campgroundId, from, to);
    }

    @Override
    public List<LiftSlotView> findLiftSlots(long campgroundId, OffsetDateTime from, OffsetDateTime to,
                                             long offset, int size) {
        return mapper.findLiftSlots(campgroundId, from, to, offset, size).stream()
                .map(row -> new LiftSlotView(row.liftSlotId(), row.liftId(), row.liftCode(), row.liftName(),
                        row.startAt(), row.endAt(), row.capacity(), row.remainingCapacity(),
                        row.basePrice(), row.currency()))
                .toList();
    }
}
