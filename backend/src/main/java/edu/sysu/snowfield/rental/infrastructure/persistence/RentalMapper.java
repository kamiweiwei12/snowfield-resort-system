package edu.sysu.snowfield.rental.infrastructure.persistence;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import edu.sysu.snowfield.rental.application.RentalCatalogPort.EquipmentModelView;
import edu.sysu.snowfield.rental.application.RentalFulfillmentPort.Rental;
import edu.sysu.snowfield.rental.application.RentalReservationPort.EquipmentModel;

/** 装备目录、占用、履约与流水的全部 SQL；只在本 Mapper 访问装备表。 */
@Mapper
public interface RentalMapper {

    @Select("""
            SELECT model_id, campground_id, code, name, tracking_mode, rental_price, deposit_amount, status
            FROM equipment_model WHERE model_id = #{id}
            """)
    EquipmentModel findModel(@Param("id") long id);

    @Select("""
            SELECT model_id, campground_id, code, name, tracking_mode, rental_price, deposit_amount, status
            FROM equipment_model WHERE model_id = #{id} FOR UPDATE
            """)
    EquipmentModel lockModel(@Param("id") long id);

    @Select("SELECT asset_id, model_id, status FROM equipment_asset WHERE asset_id = #{id}")
    AssetRow findAsset(@Param("id") long id);

    @Select("SELECT asset_id, model_id, status FROM equipment_asset WHERE asset_id = #{id} FOR UPDATE")
    AssetRow findAssetForUpdate(@Param("id") long id);

    @Select("""
            SELECT COALESCE(sum(quantity), 0)::integer
            FROM equipment_rental
            WHERE model_id = #{modelId}
              AND status IN ('RESERVED','PICKED_UP','OVERDUE')
              AND rental_period && tstzrange(#{from}, #{to}, '[)')
            """)
    int overlappingReserved(@Param("modelId") long modelId,
                            @Param("from") OffsetDateTime from, @Param("to") OffsetDateTime to);

    @Select("""
            SELECT COALESCE(max(es.total_quantity - es.maintenance_quantity), 0)::integer
            FROM equipment_stock es WHERE es.model_id = #{modelId}
            """)
    int bulkTotalMinusMaintenance(@Param("modelId") long modelId);

    @Select("SELECT clock_timestamp()")
    OffsetDateTime databaseTime();

    // A39: a booking period can end before the physical equipment comes back.
    @Select("""
            SELECT COALESCE(sum(quantity), 0) FROM equipment_rental
            WHERE model_id = #{modelId} AND status IN ('PICKED_UP', 'OVERDUE')
            """)
    long outstandingQuantity(@Param("modelId") long modelId);

    @Select("""
            SELECT count(*)
            FROM equipment_rental_asset own JOIN equipment_asset a USING (asset_id)
            WHERE own.rental_id = #{rentalId} AND own.status = 'RESERVED'
              AND a.model_id = #{modelId} AND a.status NOT IN ('RETIRED', 'RENTED')
              AND NOT EXISTS (
                  SELECT 1 FROM equipment_rental_asset other
                  WHERE other.asset_id = own.asset_id AND other.status IN ('PICKED_UP', 'OVERDUE'))
              AND NOT EXISTS (
                  SELECT 1 FROM equipment_maintenance m
                  WHERE m.asset_id = own.asset_id AND m.status IN ('OPEN', 'IN_PROGRESS')
                    AND (m.period && own.rental_period OR lower(m.period) <= clock_timestamp()))
            """)
    int issuableAssets(@Param("rentalId") long rentalId, @Param("modelId") long modelId);

    @Select("SELECT stock_id FROM equipment_stock WHERE model_id = #{modelId} FOR UPDATE")
    Long lockStock(@Param("modelId") long modelId);

    @Select("""
            SELECT count(*)::integer FROM equipment_asset a
            WHERE a.model_id = #{modelId} AND a.status = 'AVAILABLE'
              AND NOT EXISTS (SELECT 1 FROM equipment_rental_asset ra
                WHERE ra.asset_id = a.asset_id
                  AND ra.status IN ('RESERVED','PICKED_UP','OVERDUE')
                  AND ra.rental_period && tstzrange(#{from}, #{to}, '[)'))
              AND NOT EXISTS (SELECT 1 FROM equipment_maintenance m
                WHERE m.asset_id = a.asset_id
                  AND m.status IN ('OPEN','IN_PROGRESS')
                  AND m.period && tstzrange(#{from}, #{to}, '[)'))
            """)
    int countAvailableAssets(@Param("modelId") long modelId,
                             @Param("from") OffsetDateTime from, @Param("to") OffsetDateTime to);

    @Select("""
            SELECT count(*) > 0 FROM equipment_maintenance
            WHERE asset_id = #{assetId}
              AND status IN ('OPEN','IN_PROGRESS')
              AND period && tstzrange(#{from}, #{to}, '[)')
            """)
    boolean hasActiveMaintenanceOverlap(@Param("assetId") long assetId,
                                        @Param("from") OffsetDateTime from, @Param("to") OffsetDateTime to);

    @Select("""
            SELECT a.asset_id
            FROM equipment_asset a
            WHERE a.model_id = #{modelId} AND a.status = 'AVAILABLE'
              AND NOT EXISTS (
                SELECT 1 FROM equipment_rental_asset ra
                WHERE ra.asset_id = a.asset_id
                  AND ra.status IN ('RESERVED','PICKED_UP','OVERDUE')
                  AND ra.rental_period && tstzrange(#{from}, #{to}, '[)'))
              AND NOT EXISTS (
                SELECT 1 FROM equipment_maintenance m
                WHERE m.asset_id = a.asset_id
                  AND m.status IN ('OPEN','IN_PROGRESS')
                  AND m.period && tstzrange(#{from}, #{to}, '[)'))
            ORDER BY a.asset_id
            LIMIT 1
            """)
    Long findAvailableAsset(@Param("modelId") long modelId,
                            @Param("from") OffsetDateTime from, @Param("to") OffsetDateTime to);

    @Insert("""
            INSERT INTO equipment_rental
              (order_item_id, model_id, rental_period, quantity, status)
            VALUES (#{orderItemId}, #{modelId},
                    tstzrange(#{from}, #{to}, '[)'), #{quantity}, #{status})
            """)
    @org.apache.ibatis.annotations.Options(useGeneratedKeys = true, keyProperty = "rentalId", keyColumn = "rental_id")
    int insertRental(RentalInsert rental);

    @Select("SELECT rental_id FROM equipment_rental WHERE order_item_id = #{orderItemId}")
    Long findRentalIdByItem(@Param("orderItemId") long orderItemId);

    @Insert("""
            INSERT INTO equipment_rental_asset (rental_id, asset_id, rental_period, status)
            VALUES (#{rentalId}, #{assetId}, tstzrange(#{from}, #{to}, '[)'), #{status})
            """)
    int bindAsset(@Param("rentalId") long rentalId, @Param("assetId") long assetId,
                  @Param("from") OffsetDateTime from, @Param("to") OffsetDateTime to,
                  @Param("status") String status);

    @Insert("""
            INSERT INTO inventory_movement
              (model_id, asset_id, order_item_id, movement_type, quantity, operator_id, note)
            VALUES (#{m.modelId}, #{m.assetId}, #{m.orderItemId}, #{m.movementType},
                    #{m.quantity}, #{m.operatorId}, #{m.note})
            """)
    int recordMovement(@Param("m") edu.sysu.snowfield.rental.application.RentalReservationPort.NewMovement movement);

    @Select("""
            SELECT o.order_id FROM customer_order o
            JOIN order_item i USING (order_id)
            JOIN equipment_rental r USING (order_item_id)
            WHERE r.rental_id = #{id} FOR UPDATE OF o
            """)
    Long lockOrderForRental(@Param("id") long id);

    @Select("""
            SELECT er.rental_id, er.order_item_id, er.model_id, em.name AS model_name, em.tracking_mode,
                   lower(er.rental_period) AS start_at, upper(er.rental_period) AS end_at,
                   er.quantity, er.status, er.picked_up_at, er.overdue_at, er.returned_at,
                   o.status AS order_status, oi.status AS order_item_status
            FROM equipment_rental er
            JOIN equipment_model em ON em.model_id = er.model_id
            JOIN order_item oi ON oi.order_item_id = er.order_item_id
            JOIN customer_order o ON o.order_id = oi.order_id
            WHERE er.rental_id = #{id} FOR UPDATE OF er
            """)
    RentalRow findRentalForUpdate(@Param("id") long id);

    @Select("""
            SELECT er.rental_id, er.order_item_id, er.model_id, em.name AS model_name, em.tracking_mode,
                   lower(er.rental_period) AS start_at, upper(er.rental_period) AS end_at,
                   er.quantity, er.status, er.picked_up_at, er.overdue_at, er.returned_at,
                   o.status AS order_status, oi.status AS order_item_status
            FROM equipment_rental er
            JOIN equipment_model em ON em.model_id = er.model_id
            JOIN order_item oi ON oi.order_item_id = er.order_item_id
            JOIN customer_order o ON o.order_id = oi.order_id
            WHERE er.rental_id = #{id}
            """)
    RentalRow findRental(@Param("id") long id);

    @Select("SELECT asset_id FROM equipment_rental_asset WHERE rental_id = #{id} ORDER BY asset_id")
    List<Long> findAssetIds(@Param("id") long id);

    @Select("""
            SELECT ra.rental_id FROM equipment_rental_asset ra
            WHERE ra.asset_id = #{assetId}
              AND ra.status IN ('RESERVED','PICKED_UP','OVERDUE')
              AND ra.rental_period && tstzrange(#{from}, #{to}, '[)')
            """)
    List<Long> findRentalByAssetInPeriod(@Param("assetId") long assetId,
                                         @Param("from") OffsetDateTime from, @Param("to") OffsetDateTime to);

    @Update("""
            UPDATE equipment_rental
            SET status = #{status}, picked_up_at = #{pickedUpAt},
                returned_at = #{returnedAt}, overdue_at = #{overdueAt}, updated_at = now()
            WHERE rental_id = #{id}
              AND (#{status} <> 'PICKED_UP' OR (status = 'RESERVED' AND rental_period @> statement_timestamp()))
            """)
    int updateRental(@Param("id") long id, @Param("status") String status,
                     @Param("pickedUpAt") OffsetDateTime pickedUpAt,
                     @Param("returnedAt") OffsetDateTime returnedAt,
                     @Param("overdueAt") OffsetDateTime overdueAt);

    @Update("UPDATE equipment_rental_asset SET status = #{status} WHERE rental_id = #{id}")
    int updateRentalAssetStatus(@Param("id") long id, @Param("status") String status);

    @Insert("""
            INSERT INTO equipment_maintenance (asset_id, period, status, description, cost)
            VALUES (#{assetId}, tstzrange(#{from}, #{to}, '[)'), 'OPEN', #{description}, #{cost})
            """)
    @org.apache.ibatis.annotations.Options(useGeneratedKeys = true, keyProperty = "maintenanceId", keyColumn = "maintenance_id")
    int insertMaintenance(MaintenanceInsert maintenance);

    @Select("""
            SELECT m.maintenance_id, m.asset_id, a.model_id, m.status
            FROM equipment_maintenance m
            JOIN equipment_asset a ON a.asset_id = m.asset_id
            WHERE m.maintenance_id = #{id}
            """)
    MaintenanceRow findMaintenance(@Param("id") long id);

    @Select("""
            SELECT m.maintenance_id, m.asset_id, a.model_id, m.status
            FROM equipment_maintenance m
            JOIN equipment_asset a ON a.asset_id = m.asset_id
            WHERE m.maintenance_id = #{id} FOR UPDATE OF m, a
            """)
    MaintenanceRow findMaintenanceForUpdate(@Param("id") long id);

    @Update("""
            UPDATE equipment_maintenance SET status = 'COMPLETED', updated_at = now()
            WHERE maintenance_id = #{id} AND status IN ('OPEN','IN_PROGRESS')
            """)
    int completeMaintenance(@Param("id") long id);

    @Select("""
            SELECT count(*)::integer FROM equipment_maintenance
            WHERE asset_id = #{assetId} AND maintenance_id <> #{excludedId}
              AND status IN ('OPEN','IN_PROGRESS')
            """)
    int countOtherActiveMaintenance(@Param("assetId") long assetId,
                                    @Param("excludedId") long excludedId);

    @Update("UPDATE equipment_asset SET status = #{status} WHERE asset_id = #{id}")
    int updateAssetStatus(@Param("id") long id, @Param("status") String status);

    @Select("SELECT count(*) > 0 FROM equipment_asset WHERE asset_id = #{assetId} AND model_id = #{modelId}")
    boolean assetBelongsToModel(@Param("assetId") long assetId, @Param("modelId") long modelId);

    @Select("""
            SELECT rental_id FROM equipment_rental
            WHERE status = 'PICKED_UP' AND upper(rental_period) <= now()
            ORDER BY rental_id
            LIMIT #{limit}
            FOR UPDATE SKIP LOCKED
            """)
    List<Long> lockDuePickups(@Param("limit") int limit);

    @Select("""
            SELECT rental_id FROM equipment_rental
            WHERE order_item_id IN (SELECT order_item_id FROM order_item WHERE order_id = #{orderId})
              AND status IN ('RESERVED','PICKED_UP','OVERDUE')
            """)
    List<Long> findActiveRentalsForOrder(@Param("orderId") long orderId);

    @Select("SELECT model_id, quantity FROM equipment_rental WHERE rental_id = #{id}")
    RentalSummary findRentalSummary(@Param("id") long id);

    @Select("""
            SELECT em.model_id, em.campground_id, em.code, em.name, em.tracking_mode,
                   em.rental_price, em.deposit_amount,
                   CASE WHEN em.tracking_mode = 'BULK'
                     THEN GREATEST(0, COALESCE(es.total_quantity,0) - COALESCE(es.maintenance_quantity,0)
                          - COALESCE((SELECT sum(er.quantity) FROM equipment_rental er
                              WHERE er.model_id = em.model_id
                                AND er.status IN ('RESERVED','PICKED_UP','OVERDUE')
                                AND er.rental_period && tstzrange(#{from}, #{to}, '[)')),0))
                     ELSE (SELECT count(*)::integer FROM equipment_asset a
                           WHERE a.model_id = em.model_id AND a.status = 'AVAILABLE'
                             AND NOT EXISTS (SELECT 1 FROM equipment_rental_asset ra
                               WHERE ra.asset_id = a.asset_id
                                 AND ra.status IN ('RESERVED','PICKED_UP','OVERDUE')
                                 AND ra.rental_period && tstzrange(#{from}, #{to}, '[)'))
                             AND NOT EXISTS (SELECT 1 FROM equipment_maintenance m
                               WHERE m.asset_id = a.asset_id
                                 AND m.status IN ('OPEN','IN_PROGRESS')
                                 AND m.period && tstzrange(#{from}, #{to}, '[)')))
                   END AS available_quantity,
                   em.status
            FROM equipment_model em
            LEFT JOIN equipment_stock es ON es.model_id = em.model_id
            WHERE em.campground_id = #{campgroundId} AND em.status = 'ACTIVE'
            ORDER BY em.model_id
            """)
    List<EquipmentModelViewRow> findModels(@Param("campgroundId") long campgroundId,
                                           @Param("from") OffsetDateTime from, @Param("to") OffsetDateTime to);

    record RentalRow(long rentalId, long orderItemId, long modelId, String modelName, String trackingMode,
                     OffsetDateTime startAt, OffsetDateTime endAt, int quantity, String status,
                     OffsetDateTime pickedUpAt, OffsetDateTime overdueAt, OffsetDateTime returnedAt,
                     String orderStatus, String orderItemStatus) {
    }

    record AssetRow(long assetId, long modelId, String status) {
    }

    record MaintenanceRow(long maintenanceId, long assetId, long modelId, String status) {
    }

    record RentalSummary(long modelId, int quantity) {
    }

    record EquipmentModelViewRow(long modelId, long campgroundId, String code, String name,
                                 String trackingMode, BigDecimal rentalPrice, BigDecimal depositAmount,
                                 int availableQuantity, String status) {
    }

    /** 可变主键回填载体。 */
    static class RentalInsert {
        long orderItemId;
        long modelId;
        OffsetDateTime from;
        OffsetDateTime to;
        int quantity;
        String status;
        long rentalId;

        RentalInsert(long orderItemId, long modelId, OffsetDateTime from, OffsetDateTime to,
                     int quantity, String status) {
            this.orderItemId = orderItemId;
            this.modelId = modelId;
            this.from = from;
            this.to = to;
            this.quantity = quantity;
            this.status = status;
        }

        public long getRentalId() {
            return rentalId;
        }
    }

    static class MaintenanceInsert {
        long assetId;
        OffsetDateTime from;
        OffsetDateTime to;
        String description;
        BigDecimal cost;
        long maintenanceId;

        MaintenanceInsert(long assetId, OffsetDateTime from, OffsetDateTime to,
                          String description, BigDecimal cost) {
            this.assetId = assetId;
            this.from = from;
            this.to = to;
            this.description = description;
            this.cost = cost;
        }

        public long getMaintenanceId() {
            return maintenanceId;
        }
    }
}
