package edu.sysu.snowfield.rental.application;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import edu.sysu.snowfield.common.web.BusinessException;
import edu.sysu.snowfield.common.web.ErrorCode;
import edu.sysu.snowfield.order.application.OrderFulfillmentService;
import edu.sysu.snowfield.rental.application.RentalFulfillmentPort.Asset;
import edu.sysu.snowfield.rental.application.RentalFulfillmentPort.Maintenance;
import edu.sysu.snowfield.rental.application.RentalFulfillmentPort.Rental;
import edu.sysu.snowfield.rental.application.RentalReservationPort.NewMovement;

/** 装备履约用例：取件、归还（含损坏维修）、维修与逾期扫描。 */
@Service
public class RentalFulfillmentService {

    private static final int DEFAULT_BATCH_SIZE = 100;

    private final RentalFulfillmentPort fulfillment;

    private final OrderFulfillmentService orders;

    public RentalFulfillmentService(RentalFulfillmentPort fulfillment, OrderFulfillmentService orders) {
        this.orders = orders;
        this.fulfillment = fulfillment;
    }

    /** 取件：仅 RESERVED 可转 PICKED_UP；同步 rental_asset 状态并写 PICK_UP 流水。 */
    @Transactional
    public Rental pickup(long rentalId, long operatorId) {
        Rental rental = fulfillment.findRentalForUpdate(rentalId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "租赁不存在：" + rentalId));
        if (!("CONFIRMED".equals(rental.orderStatus()) || "IN_USE".equals(rental.orderStatus()))
                || !"CONFIRMED".equals(rental.orderItemStatus())) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION,
                    "订单尚未支付确认，不能取件");
        }
        if (!"RESERVED".equals(rental.status())) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION,
                    "只有 RESERVED 租赁可以取件，当前：" + rental.status());
        }
        // Use a separate read after the model lock so a waiting pickup sees the previous commit.
        fulfillment.lockModel(rental.modelId())
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND));
        boolean available = fulfillment.canIssue(rental);
        OffsetDateTime now = fulfillment.databaseTime();
        if (now.isBefore(rental.startAt()) || !now.isBefore(rental.endAt())) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION, "当前不在取件时段内");
        }
        if (!available) {
            throw new BusinessException(ErrorCode.INVENTORY_INSUFFICIENT, "可发装备不足，请核对未归还装备和维修记录");
        }
        if (fulfillment.updateRental(rentalId, "PICKED_UP", now, null, null) != 1) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION);
        }
        fulfillment.updateRentalAssetStatus(rentalId, "PICKED_UP");
        orders.pickup(rental.orderItemId(), operatorId);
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
        OffsetDateTime now = fulfillment.databaseTime();
        if (fulfillment.updateRental(rentalId, "RETURNED", rental.pickedUpAt(), now, rental.overdueAt()) != 1) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION);
        }
        fulfillment.updateRentalAssetStatus(rentalId, "RETURNED");
        orders.returned(rental.orderItemId(), operatorId);
        recordMovement(rental, "RETURN", operatorId, "EQUIPMENT_RETURN");

        if (damage != null) {
            fulfillment.lockModel(rental.modelId());
            List<Long> assetIds = fulfillment.findAssetIds(rentalId);
            for (long assetId : assetIds) {
                fulfillment.findAssetForUpdate(assetId)
                        .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND,
                                "装备资产不存在：" + assetId));
                List<Long> conflicting = fulfillment.findRentalByAssetInPeriod(
                        assetId, now, now.plusDays(7));
                if (!conflicting.isEmpty()) {
                    throw new BusinessException(ErrorCode.INVENTORY_INSUFFICIENT,
                            "损坏维修区间与后续有效租赁冲突：" + assetId);
                }
                if (fulfillment.hasActiveMaintenanceOverlap(assetId, now, now.plusDays(7))) {
                    throw new BusinessException(ErrorCode.INVENTORY_INSUFFICIENT,
                            "损坏维修区间与现有维修冲突：" + assetId);
                }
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
        Asset asset = fulfillment.findAsset(assetId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND,
                        "装备资产不存在：" + assetId));
        fulfillment.lockModel(asset.modelId());
        asset = fulfillment.findAssetForUpdate(assetId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND,
                        "装备资产不存在：" + assetId));
        if ("RETIRED".equals(asset.status())) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION, "已退役资产不能进入维修");
        }
        List<Long> conflicting = fulfillment.findRentalByAssetInPeriod(assetId, from, to);
        if (!conflicting.isEmpty()) {
            throw new BusinessException(ErrorCode.INVENTORY_INSUFFICIENT,
                    "资产在维修区间内存在有效租赁：" + assetId);
        }
        if (fulfillment.hasActiveMaintenanceOverlap(assetId, from, to)) {
            throw new BusinessException(ErrorCode.INVENTORY_INSUFFICIENT,
                    "资产在该区间已有有效维修：" + assetId);
        }
        long id = fulfillment.createMaintenance(assetId, from, to, description, cost);
        fulfillment.updateAssetStatus(assetId, "MAINTENANCE");
        recordMovement(new NewMovement(asset.modelId(), assetId, null,
                "MAINTENANCE_IN", 1, operatorId, "MANUAL_MAINTENANCE"));
        return id;
    }

    /** 完成维修：按型号锁与维修行锁收口状态，写 MAINTENANCE_OUT 并恢复资产。 */
    @Transactional
    public Maintenance completeMaintenance(long maintenanceId, long operatorId) {
        Maintenance snapshot = fulfillment.findMaintenance(maintenanceId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND,
                        "维修记录不存在：" + maintenanceId));
        fulfillment.lockModel(snapshot.modelId());
        Maintenance maintenance = fulfillment.findMaintenanceForUpdate(maintenanceId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND,
                        "维修记录不存在：" + maintenanceId));
        if (!"OPEN".equals(maintenance.status()) && !"IN_PROGRESS".equals(maintenance.status())) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION,
                    "只有有效维修可以完成，当前：" + maintenance.status());
        }
        if (fulfillment.completeMaintenance(maintenanceId) != 1) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION);
        }
        if (fulfillment.countOtherActiveMaintenance(maintenance.assetId(), maintenanceId) == 0) {
            fulfillment.updateAssetStatus(maintenance.assetId(), "AVAILABLE");
        }
        recordMovement(new NewMovement(maintenance.modelId(), maintenance.assetId(), null,
                "MAINTENANCE_OUT", 1, operatorId, "MAINTENANCE_COMPLETED"));
        return new Maintenance(maintenance.maintenanceId(), maintenance.assetId(),
                maintenance.modelId(), "COMPLETED");
    }

    /** D-002 逾期扫描：分批锁定到期 PICKED_UP，幂等转 OVERDUE，不释放库存。 */
    @Transactional
    public int scanOverdue() {
        List<Long> due = fulfillment.lockDuePickups(DEFAULT_BATCH_SIZE);
        if (due.isEmpty()) return 0;
        OffsetDateTime now = fulfillment.databaseTime();
        int changed = 0;
        for (long rentalId : due) {
            Rental rental = fulfillment.findRentalForUpdate(rentalId).orElse(null);
            if (rental == null || !"PICKED_UP".equals(rental.status())) {
                continue;
            }
            if (rental.endAt() == null || rental.endAt().isAfter(now)) {
                continue;
            }
            if (fulfillment.updateRental(rentalId, "OVERDUE", rental.pickedUpAt(),
                    null, rental.overdueAt() == null ? now : rental.overdueAt()) == 1) {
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
