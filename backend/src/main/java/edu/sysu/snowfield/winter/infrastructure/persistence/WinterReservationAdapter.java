package edu.sysu.snowfield.winter.infrastructure.persistence;

import java.util.Optional;

import org.springframework.stereotype.Component;

import edu.sysu.snowfield.winter.application.WinterReservationPort;

@Component
public class WinterReservationAdapter implements WinterReservationPort {
    private final WinterReservationMapper mapper;

    public WinterReservationAdapter(WinterReservationMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public Optional<SkiSession> findSkiSession(long id, boolean locking) {
        var row = mapper.findSkiSession(id, locking);
        return Optional.ofNullable(row).map(r -> new SkiSession(r.id(), r.campgroundId(), r.productId(),
                r.productKind(), r.productName(), r.startAt(), r.endAt(), r.capacity(),
                r.reservedQuantity(), r.status(), r.basePrice()));
    }

    @Override
    public Optional<LiftSlot> findLiftSlot(long id, boolean locking) {
        var row = mapper.findLiftSlot(id, locking);
        return Optional.ofNullable(row).map(r -> new LiftSlot(r.id(), r.campgroundId(), r.liftName(),
                r.startAt(), r.endAt(), r.capacity(), r.reservedQuantity(), r.status(), r.basePrice()));
    }

    @Override
    public void reserveSki(long itemId, long id, int quantity) {
        mapper.incrementSki(id, quantity);
        mapper.insertSkiBooking(itemId, id, quantity);
    }

    @Override
    public void reserveLift(long itemId, long id, int quantity) {
        mapper.incrementLift(id, quantity);
        mapper.insertLiftBooking(itemId, id, quantity);
    }

    @Override
    public void releaseForOrder(long orderId) {
        for (var row : mapper.findSkiReleases(orderId)) {
            mapper.lockSkiForRelease(row.resourceId());
            if (mapper.decrementSki(row.resourceId(), row.quantity()) != 1) {
                throw new IllegalStateException("滑雪场次容量释放失败：" + row.resourceId());
            }
        }
        for (var row : mapper.findLiftReleases(orderId)) {
            mapper.lockLiftForRelease(row.resourceId());
            if (mapper.decrementLift(row.resourceId(), row.quantity()) != 1) {
                throw new IllegalStateException("缆车时段容量释放失败：" + row.resourceId());
            }
        }
    }
}
