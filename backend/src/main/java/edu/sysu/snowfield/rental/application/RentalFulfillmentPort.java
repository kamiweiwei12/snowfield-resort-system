package edu.sysu.snowfield.rental.application;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

/** 装备履约端口：取件、归还、维修、逾期扫描与查询。 */
public interface RentalFulfillmentPort {

    /** 锁定型号；装备预订与维修必须共用该锁串行化跨表冲突检查。 */
    Optional<RentalReservationPort.EquipmentModel> lockModel(long modelId);

    /** 读取资产型号快照，用于随后按统一顺序锁型号与资产。 */
    Optional<Asset> findAsset(long assetId);

    /** 锁定并重读资产。 */
    Optional<Asset> findAssetForUpdate(long assetId);

    Optional<Rental> findRentalForUpdate(long rentalId);

    Optional<Rental> findRental(long rentalId);

    /** 该租赁已绑定的资产ID（ASSET）。 */
    List<Long> findAssetIds(long rentalId);

    /** 资产是否处于有效维修区间（跨表协同）。 */
    boolean hasActiveMaintenanceOverlap(long assetId, OffsetDateTime from, OffsetDateTime to);

    /** 资产在 [from,to) 是否存在有效租赁（维修跨表协同，D-020）。 */
    List<Long> findRentalByAssetInPeriod(long assetId, OffsetDateTime from, OffsetDateTime to);

    /** 更新租赁状态与时间字段（pickup/return/overdue），要求行锁已持有。 */
    int updateRental(long rentalId, String status, OffsetDateTime pickedUpAt,
                     OffsetDateTime returnedAt, OffsetDateTime overdueAt);

    /** 同步租赁下所有 rental_asset 的状态。 */
    int updateRentalAssetStatus(long rentalId, String status);

    /** 同步订单项履约状态并追加状态历史。 */
    int transitionOrderItem(long orderItemId, String expectedStatus, String targetStatus,
                            long operatorId, String reason);

    /** 创建维修记录并返回 maintenanceId。 */
    long createMaintenance(long assetId, OffsetDateTime from, OffsetDateTime to,
                           String description, java.math.BigDecimal cost);

    /** 读取/锁定维修记录。 */
    Optional<Maintenance> findMaintenance(long maintenanceId);

    Optional<Maintenance> findMaintenanceForUpdate(long maintenanceId);

    /** 将有效维修转为完成。 */
    int completeMaintenance(long maintenanceId);

    /** 同一资产除指定记录外仍处于有效状态的维修数。 */
    int countOtherActiveMaintenance(long assetId, long excludedMaintenanceId);

    /** 资产转目标状态。 */
    int updateAssetStatus(long assetId, String status);

    /** 资产是否存在且属于给定型号。 */
    boolean assetBelongsToModel(long assetId, long modelId);

    /** 按ID升序锁定到期且PICKED_UP的租赁，跳过已锁行。 */
    List<Long> lockDuePickups(int limit);

    /** 写不可变库存流水。 */
    void recordMovement(RentalReservationPort.NewMovement movement);

    record Rental(long rentalId, long orderItemId, long modelId, String modelName, String trackingMode,
                  OffsetDateTime startAt, OffsetDateTime endAt, int quantity, String status,
                  OffsetDateTime pickedUpAt, OffsetDateTime overdueAt, OffsetDateTime returnedAt,
                  String orderStatus, String orderItemStatus) {
    }

    record Asset(long assetId, long modelId, String status) {
    }

    record Maintenance(long maintenanceId, long assetId, long modelId, String status) {
    }
}
