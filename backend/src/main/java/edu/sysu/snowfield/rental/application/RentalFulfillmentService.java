package edu.sysu.snowfield.rental.application;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import edu.sysu.snowfield.common.web.BusinessException;
import edu.sysu.snowfield.common.web.ErrorCode;
import edu.sysu.snowfield.rental.application.RentalFulfillmentPort.Rental;
import edu.sysu.snowfield.rental.application.RentalReservationPort.NewMovement;

/** 装备履约用例：取件、归还（含损坏维修）、维修与逾期扫描。 */
@Service
public class RentalFulfillmentService {

    private static final int DEFAULT_BATCH_SIZE = 100;

    private final RentalFulfillmentPort fulfillment;

    public RentalFulfillmentService(RentalFulfillmentPort fulfillment) {
        this.fulfillment = fulfillment;
    }

    /** 取件：仅 RESERVED 可转 PICKED_UP；同步 rental_asset 状态并写 PICK_UP 流水。 */
    @Transactional
    public Rental pickup(long rentalId, long operatorId) {
        Rental rental = fulfillment.findRentalForUpdate(rentalId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "租赁不存在：" + rentalId));
        if (!"RESERVED".equals(rental.status())) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION,
                    "只有 RESERVED 租赁可以取件，当前：" + rental.status());
        }
        OffsetDateTime now = OffsetDateTime.now();
        if (rental.startAt() != null && now.isBefore(rental.startAt())) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION,
                    "租赁尚未开始，不能取件；开始时间：" + rental.startAt());
        }
        if (fulfillment.updateRental(rentalId, "PICKED_UP", now, null, null) != 1) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION);
        }
        fulfillment.updateRentalAssetStatus(rentalId, "PICKED_UP");
        recordMovement(rental, "PICK_UP", operatorId, "EQUIPMENT_PICKUP");
        return rentalWithStatus(rentalId).orElseThrow();
    }

    /** 归还：PICKED_UP/OVERDUE 可转 RETURNED；damage 触发维修并写 MAINTENANCE_IN。 */
    @Transactional
    public Rental returnRental(long rentalId, long operatorId, Damage damage) {
        Rental rental = fulfillment.findRentalForUpdate(rentalId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "租赁不存在：" + rentalId));
        if (!"PICKED_UP".equals(rental.status()) && !"OVERDUE".equals(rental.status())) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION,
                    "只有已取件或逾期租赁可以归还，当前：" + rental.status());
        }
        OffsetDateTime now = OffsetDateTime.now();
        if (fulfillment.updateRental(rentalId, "RETURNED", rental.pickedUpAt(), now, rental.overdueAt()) != 1) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION);
        }
        fulfillment.updateRentalAssetStatus(rentalId, "RETURNED");
        recordMovement(rental, "RETURN", operatorId, "EQUIPMENT_RETURN");

        if (damage != null) {
            List<Long> assetIds = fulfillment.findAssetIds(rentalId);
            for (long assetId : assetIds) {
                fulfillment.createMaintenance(assetId, now, now.plusDays(7),
                        damage.description(), damage.cost());
                fulfillment.updateAssetStatus(assetId, "MAINTENANCE");
                recordMovement(new NewMovement(rental.modelId(), assetId, null,
                        "MAINTENANCE_IN", 1, operatorId, "DAMAGE_ON_RETURN"));
            }
        }
        return rentalWithStatus(rentalId).orElseThrow();
    }

    /** 独立维修入口：资产转 MAINTENANCE，检查有效租赁冲突（跨表协同，D-020）。 */
    @Transactional
    public long createMaintenance(long assetId, OffsetDateTime from, OffsetDateTime to,
                                  String description, BigDecimal cost, long operatorId) {
        if (from == null || to == null || !to.isAfter(from)) {
            throw new BusinessException(ErrorCode.INVALID_TIME_RANGE, "维修区间无效");
        }
        List<Long> conflicting = fulfillment.findRentalByAssetInPeriod(assetId, from, to);
        if (!conflicting.isEmpty()) {
            throw new BusinessException(ErrorCode.INVENTORY_INSUFFICIENT,
                    "资产在维修区间内存在有效租赁：" + assetId);
        }
        long id = fulfillment.createMaintenance(assetId, from, to, description, cost);
        fulfillment.updateAssetStatus(assetId, "MAINTENANCE");
        return id;
    }

    /** D-002 逾期扫描：分批锁定到期 PICKED_UP，幂等转 OVERDUE，不释放库存。 */
    @Transactional
    public int scanOverdue() {
        List<Long> due = fulfillment.lockDuePickups(DEFAULT_BATCH_SIZE);
        int changed = 0;
        for (long rentalId : due) {
            Rental rental = fulfillment.findRentalForUpdate(rentalId).orElse(null);
            if (rental == null || !"PICKED_UP".equals(rental.status())) {
                continue;
            }
            if (rental.endAt() == null || rental.endAt().isAfter(OffsetDateTime.now())) {
                continue;
            }
            if (fulfillment.updateRental(rentalId, "OVERDUE", rental.pickedUpAt(),
                    null, rental.overdueAt() == null ? OffsetDateTime.now() : rental.overdueAt()) == 1) {
                fulfillment.updateRentalAssetStatus(rentalId, "OVERDUE");
                changed++;
            }
        }
        return changed;
    }

    public Optional<Rental> find(long rentalId) {
        return fulfillment.findRental(rentalId);
    }

    /** ASSET 模式已分配的资产ID（BULK 为空）。 */
    public List<Long> assets(long rentalId) {
        return fulfillment.findAssetIds(rentalId);
    }

    private Optional<Rental> rentalWithStatus(long rentalId) {
        return fulfillment.findRental(rentalId);
    }

    private void recordMovement(Rental rental, String type, long operatorId, String note) {
        recordMovement(new NewMovement(rental.modelId(), null, null, type,
                rental.quantity(), operatorId, note));
    }

    private void recordMovement(NewMovement movement) {
        fulfillment.recordMovement(movement);
    }

    public record Damage(String description, BigDecimal cost) {
    }
}
