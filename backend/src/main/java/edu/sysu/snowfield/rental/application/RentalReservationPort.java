package edu.sysu.snowfield.rental.application;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

/** 装备占用与履约端口：由 booking 编排层在订单事务内调用。 */
public interface RentalReservationPort {

    Optional<EquipmentModel> findModel(long modelId);

    /** 锁定并读取型号快照（营地、价格、押金、追踪模式、状态）。 */
    Optional<EquipmentModel> lockModel(long modelId);

    /** BULK：锁定 equipment_stock 行（D-021），必须在计算可用量前调用。 */
    void lockStock(long modelId);

    /** BULK：汇总与 [from,to) 重叠的有效租赁数量。 */
    int overlappingReserved(long modelId, OffsetDateTime from, OffsetDateTime to);

    /** BULK：total - maintenance（可供租赁的总量，未扣重叠占用）。 */
    int bulkTotalMinusMaintenance(long modelId);

    /** ASSET：在 [from,to) 未被有效租赁/维修占用且 AVAILABLE 的资产数。 */
    int countAvailableAssets(long modelId, OffsetDateTime from, OffsetDateTime to);

    /** 某资产在 [from,to) 是否与有效维修区间重叠（跨表协同，D-020）。 */
    boolean hasActiveMaintenanceOverlap(long assetId, OffsetDateTime from, OffsetDateTime to);

    /** ASSET：按ID升序找第一个可用资产（无有效租赁/维修冲突且 AVAILABLE）。 */
    Optional<Long> findAvailableAsset(long modelId, OffsetDateTime from, OffsetDateTime to);

    /** 创建租赁主记录，返回 rentalId。 */
    long createRental(NewRental rental);

    /** 绑定具体资产到租赁（ASSET）。 */
    void bindAsset(long rentalId, long assetId, OffsetDateTime from, OffsetDateTime to, String status);

    /** 写不可变库存流水。 */
    void recordMovement(NewMovement movement);

    /** 释放订单的全部装备占用（取消/过期），返回释放数量。 */
    int releaseForOrder(long orderId);

    record EquipmentModel(long modelId, long campgroundId, String code, String name,
                          String trackingMode, java.math.BigDecimal rentalPrice,
                          java.math.BigDecimal depositAmount, String status) {
    }

    record NewRental(long orderItemId, long modelId, OffsetDateTime from, OffsetDateTime to,
                     int quantity, String status) {
    }

    record NewMovement(long modelId, Long assetId, Long orderItemId,
                       String movementType, int quantity, Long operatorId, String note) {
    }
}
